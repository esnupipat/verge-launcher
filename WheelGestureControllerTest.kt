package com.esnupi.vergelauncher.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Replays gestures with explicit timestamps; no real clock is involved. Spec numbers are written
 * as literals on purpose so a change to the controller's constants fails a test.
 */
class WheelGestureControllerTest {

    private class Harness(itemCount: Int = 12, config: WheelConfig = WheelConfig()) {
        val controller = WheelGestureController(config).apply { setItemCount(itemCount) }
        var nowMs = 1_000L
            private set
        val state: WheelState get() = controller.state

        fun down() = controller.onDown(nowMs)
        fun move(dxDp: Float, dyDp: Float) = controller.onMove(nowMs, dxDp, dyDp)
        fun release() = controller.onRelease(nowMs)

        /** Advances time in 16 ms frames, ending exactly [ms] later. */
        fun advance(ms: Long) {
            var left = ms
            while (left > 0) {
                val step = minOf(left, FRAME_MS)
                nowMs += step
                controller.onFrame(nowMs)
                left -= step
            }
        }

        fun launches() = controller.drainEffects().filterIsInstance<WheelEffect.Launch>()
    }

    // ---- Reveal and collapse ---------------------------------------------------------------

    @Test
    fun `touch down with no items is rejected and stays idle`() {
        val h = Harness(itemCount = 0)
        assertFalse(h.down())
        assertEquals(WheelPhase.Idle, h.state.phase)
    }

    @Test
    fun `touch down reveals the strip with an ease-out over 140 ms`() {
        val h = Harness()
        assertTrue(h.down())
        h.advance(70)
        assertEquals(0.875f, h.state.reveal, 0.001f) // 1 - (1 - 0.5)^3
        h.advance(70)
        assertEquals(1f, h.state.reveal, 0f)
        assertEquals(WheelPhase.Active, h.state.phase)
    }

    @Test
    fun `release collapses with an ease-in over 180 ms then goes idle`() {
        val h = Harness()
        h.down()
        h.advance(200)
        h.release()
        h.advance(90)
        assertEquals(0.875f, h.state.reveal, 0.001f) // 1 - 0.5^3
        assertEquals(WheelPhase.Collapsing, h.state.phase)
        h.advance(90)
        assertEquals(0f, h.state.reveal, 0f)
        assertEquals(WheelPhase.Idle, h.state.phase)
    }

    @Test
    fun `touching again while collapsing reopens from the current reveal`() {
        val h = Harness()
        h.down()
        h.advance(200)
        h.release()
        h.advance(90)
        val partial = h.state.reveal
        assertTrue(h.down())
        h.advance(16)
        assertTrue(h.state.reveal > partial)
        assertEquals(WheelPhase.Active, h.state.phase)
    }

    // ---- Dead zone and direct drag ---------------------------------------------------------

    @Test
    fun `movement inside the 14 dp dead zone does not move the list`() {
        val h = Harness()
        h.down()
        h.move(0f, 14f)
        h.move(0f, -14f)
        h.advance(100)
        assertEquals(0f, h.state.targetScrollDp, 0f)
        assertEquals(0f, h.state.scrollDp, 0f)
    }

    @Test
    fun `movement beyond the dead zone counts from its edge`() {
        val h = Harness()
        h.down()
        h.move(0f, 24f) // 10 dp past the dead zone, times 0.6 sensitivity
        assertEquals(6f, h.state.targetScrollDp, 0.01f)
    }

    @Test
    fun `dragging inside 100 dp moves the list directly and roll speed scales it`() {
        val normal = Harness()
        normal.down()
        normal.move(0f, 14f + 50f)
        assertEquals(30f, normal.state.targetScrollDp, 0.01f)

        val fast = Harness(config = WheelConfig(rollSpeed = 2f))
        fast.down()
        fast.move(0f, 14f + 50f)
        assertEquals(60f, fast.state.targetScrollDp, 0.01f)
    }

    @Test
    fun `beyond 100 dp the list scrolls at a distance scaled speed that is capped`() {
        fun targetAfterOneSixthSecond(dyDp: Float): Float {
            val h = Harness()
            h.down()
            h.move(0f, dyDp)
            h.advance(96) // six 16 ms frames
            return h.state.targetScrollDp
        }

        // 60 dp from the fine zone plus speed * 0.096 s
        assertEquals(60f + 125f * 0.096f, targetAfterOneSixthSecond(14f + 100f + 50f), 0.5f)
        val atCap = targetAfterOneSixthSecond(14f + 100f + 200f)
        assertEquals(60f + 500f * 0.096f, atCap, 0.5f)
        assertEquals(atCap, targetAfterOneSixthSecond(14f + 100f + 2_000f), 0.01f)
    }

    // ---- Snap ------------------------------------------------------------------------------

    @Test
    fun `snap waits for 120 ms of stillness then moves to the nearest item`() {
        val h = Harness()
        h.down()
        h.move(0f, 14f + 60f) // target 36 dp, nearest item is index 1 at 52 dp
        h.advance(112)
        assertEquals(36f, h.state.targetScrollDp, 0.01f)
        h.advance(16)
        assertEquals(52f, h.state.targetScrollDp, 0.01f)
    }

    @Test
    fun `moving again restarts the snap timer`() {
        val h = Harness()
        h.down()
        h.move(0f, 14f + 60f)
        h.advance(100)
        h.move(0f, 14f + 61f)
        h.advance(100) // 200 ms after the first move, but only 100 ms after the second
        assertEquals(36.6f, h.state.targetScrollDp, 0.01f)
        h.advance(300)
        assertEquals(52f, h.state.targetScrollDp, 0.01f)
    }

    @Test
    fun `snap spring settles on the item without overshoot`() {
        val h = Harness()
        h.down()
        h.move(0f, 14f + 60f)
        h.advance(128) // snap has just fired
        var peak = h.state.scrollDp
        repeat(60) {
            h.advance(16)
            peak = maxOf(peak, h.state.scrollDp)
        }
        assertTrue("overshot to $peak", peak <= 52f + 0.01f)
        assertEquals(52f, h.state.scrollDp, 0.01f)
        assertEquals(1, h.state.activeIndex)
    }

    // ---- Ring and launch -------------------------------------------------------------------

    @Test
    fun `ring waits 500 ms at rest then fills linearly and launches the active item`() {
        val h = Harness()
        h.down()
        h.advance(500)
        assertEquals(0f, h.state.ringProgress, 0f)

        h.advance(100)
        assertEquals(0.074f, h.state.ringProgress, 0.01f) // 52 ms into a 700 ms fill
        h.advance(600)
        assertEquals(0.93f, h.state.ringProgress, 0.01f)
        assertTrue(h.launches().isEmpty())

        h.advance(48)
        assertEquals(listOf(WheelEffect.Launch(0)), h.launches())
        assertEquals(WheelPhase.Collapsing, h.state.phase)
        assertEquals(0f, h.state.ringProgress, 0f)
    }

    @Test
    fun `ring duration follows the config`() {
        val h = Harness(config = WheelConfig(ringDurationMs = 300L))
        h.down()
        h.advance(900) // settle ~548 ms + 300 ms fill = ~848 ms
        assertEquals(listOf(WheelEffect.Launch(0)), h.launches())
    }

    @Test
    fun `ring does not run while the list is moving`() {
        val h = Harness()
        h.down()
        h.move(0f, 14f + 300f) // auto scroll
        repeat(60) {
            h.advance(16)
            assertEquals(0f, h.state.ringProgress, 0f)
        }
        assertTrue(h.launches().isEmpty())
    }

    @Test
    fun `jitter inside the dead zone does not cancel the ring`() {
        val h = Harness()
        h.down()
        h.advance(600)
        val before = h.state.ringProgress
        assertTrue(before > 0f)

        h.move(0f, 10f)
        h.move(5f, -8f)
        h.advance(100)
        assertTrue(h.state.ringProgress > before)
    }

    @Test
    fun `movement outside the dead zone cancels the ring`() {
        val h = Harness()
        h.down()
        h.advance(600)
        assertTrue(h.state.ringProgress > 0f)

        h.move(0f, 40f)
        assertEquals(0f, h.state.ringProgress, 0f)
        h.advance(100)
        assertEquals(0f, h.state.ringProgress, 0f)
    }

    @Test
    fun `releasing before completion cancels the launch`() {
        val h = Harness()
        h.down()
        h.advance(900)
        assertTrue(h.state.ringProgress > 0f)

        h.release()
        assertEquals(0f, h.state.ringProgress, 0f)
        h.advance(2_000)
        assertTrue(h.launches().isEmpty())
        assertEquals(WheelPhase.Idle, h.state.phase)
    }

    @Test
    fun `after a launch the rest of the gesture is ignored`() {
        val h = Harness()
        h.down()
        h.advance(1_300)
        assertEquals(1, h.launches().size)

        h.move(0f, 100f)
        h.release()
        h.advance(1_000)
        assertTrue(h.launches().isEmpty())
        assertEquals(WheelPhase.Idle, h.state.phase)
    }

    // ---- Dismiss ---------------------------------------------------------------------------

    @Test
    fun `a horizontal swipe beyond 100 dp dismisses without launching`() {
        val h = Harness()
        h.down()
        h.move(101f, 0f)
        assertEquals(WheelPhase.Collapsing, h.state.phase)
        h.advance(200)
        assertEquals(WheelPhase.Idle, h.state.phase)
        assertTrue(h.launches().isEmpty())
    }

    @Test
    fun `exactly 100 dp sideways does not dismiss`() {
        val h = Harness()
        h.down()
        h.move(100f, 0f)
        assertEquals(WheelPhase.Active, h.state.phase)
        h.move(-100f, 0f)
        assertEquals(WheelPhase.Active, h.state.phase)
    }

    @Test
    fun `dismissing cancels a ring that is already filling`() {
        val h = Harness()
        h.down()
        h.advance(700)
        assertTrue(h.state.ringProgress > 0f)

        h.move(-150f, 0f)
        assertEquals(0f, h.state.ringProgress, 0f)
        h.advance(5_000)
        assertTrue(h.launches().isEmpty())
    }

    // ---- Haptics and resume ----------------------------------------------------------------

    @Test
    fun `one haptic tick fires for each change of the active item`() {
        val h = Harness()
        h.down()
        h.move(0f, 14f + 300f)
        var lastIndex = h.state.activeIndex
        var changes = 0
        var ticks = 0
        repeat(100) {
            h.advance(16)
            if (h.state.activeIndex != lastIndex) {
                changes++
                lastIndex = h.state.activeIndex
            }
            ticks += h.controller.drainEffects().count { it == WheelEffect.HapticTick }
        }
        assertTrue(changes >= 3)
        assertEquals(changes, ticks)
    }

    @Test
    fun `no haptic tick when the active item stays the same`() {
        val h = Harness()
        h.down()
        h.move(0f, 14f + 20f) // target 12 dp, still item 0
        h.advance(400)
        assertEquals(0, h.state.activeIndex)
        assertTrue(h.controller.drainEffects().isEmpty())
    }

    @Test
    fun `the next gesture resumes at the item the last one ended on`() {
        val h = Harness()
        h.down()
        h.move(0f, 14f + 60f)
        h.advance(400)
        assertEquals(1, h.state.activeIndex)
        h.release()
        h.advance(300)
        assertEquals(WheelPhase.Idle, h.state.phase)

        h.down()
        assertEquals(52f, h.state.scrollDp, 0.01f)
        assertEquals(1, h.state.activeIndex)
    }

    // ---- List and config changes -----------------------------------------------------------

    @Test
    fun `emptying the list during a gesture ends it`() {
        val h = Harness(itemCount = 3)
        h.down()
        h.controller.setItemCount(0)
        h.advance(16)
        assertEquals(WheelPhase.Collapsing, h.state.phase)
    }

    @Test
    fun `out of range settings are clamped`() {
        val controller = WheelGestureController(WheelConfig(rollSpeed = 9f, friction = -1f, visibleApps = 4, ringDurationMs = 10L))
        assertEquals(2f, controller.config.rollSpeed, 0f)
        assertEquals(0f, controller.config.friction, 0f)
        assertEquals(5, controller.config.visibleApps)
        assertEquals(300L, controller.config.ringDurationMs)
    }

    private companion object {
        const val FRAME_MS = 16L
    }
}
