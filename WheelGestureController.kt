package com.esnupi.vergelauncher.gesture

import com.esnupi.vergelauncher.gesture.WheelGeometry.PITCH_DP
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Edge-wheel gesture state machine. Pure Kotlin: no Android or Compose types, no clocks, no threads.
 *
 * The caller feeds it pointer events and frame ticks, each with a monotonic timestamp in
 * milliseconds, and reads back [state] and [drainEffects]. All timing is deadline arithmetic on
 * those timestamps, so a test can replay any gesture deterministically.
 *
 * Flow: [onDown] opens the strip. [onMove] offsets (dp, from the touch-down point) steer the list.
 * After 120 ms of stillness the nearest item snaps onto the target line with a spring. Once
 * snapped and at rest for 500 ms the ring fills over [WheelConfig.ringDurationMs] and the app
 * launches. [onRelease] before completion, or a horizontal swipe beyond 100 dp, cancels.
 *
 * Three cancellable timers (snap, settle, ring) are cancelled whenever the list moves, the active
 * target changes, the gesture is dismissed or released, or the app launches.
 */
class WheelGestureController(config: WheelConfig = WheelConfig()) {

    var config: WheelConfig = config.sanitized()
        set(value) {
            field = value.sanitized()
        }

    val state: WheelState
        get() = WheelState(
            phase = phase,
            reveal = reveal,
            scrollDp = scrollDp,
            targetScrollDp = targetScrollDp,
            activeIndex = activeIndex,
            ringProgress = ringProgress,
        )

    private var phase = WheelPhase.Idle
    private var itemCount = 0

    // Positions are dp along the list axis.
    private var fingerYDp = 0f // dead-zone-adjusted finger offset from touch-down
    private var scrollBaseDp = 0f // list position the finger offset is added to
    private var targetScrollDp = 0f
    private var scrollDp = 0f
    private var restingScrollDp = 0f // where the next gesture resumes
    private var velocityDpPerSec = 0f
    private var activeIndex = 0
    private var snapped = true
    private var springActive = false

    private val snapTimer = Timer()
    private val settleTimer = Timer()
    private val ringTimer = Timer()
    private var ringProgress = 0f

    private var reveal = 0f
    private var revealFrom = 0f
    private var revealTo = 0f
    private var revealStartMs = 0L
    private var revealDurationMs = REVEAL_OPEN_MS
    private var revealFinished = true

    private var lastFrameMs = 0L
    private val pendingEffects = ArrayList<WheelEffect>()

    /** Tells the controller how many items the list has. Call whenever the app list changes. */
    fun setItemCount(count: Int) {
        itemCount = count.coerceAtLeast(0)
        val maxScroll = maxScrollDp()
        scrollDp = scrollDp.coerceIn(0f, maxScroll)
        targetScrollDp = targetScrollDp.coerceIn(0f, maxScroll)
        restingScrollDp = restingScrollDp.coerceIn(0f, maxScroll)
        scrollBaseDp = scrollBaseDp.coerceAtMost(maxScroll + slackDp())
        activeIndex = indexFor(scrollDp)
    }

    /** Finger down on the edge zone. Returns false (and stays idle) when there is nothing to show. */
    fun onDown(nowMs: Long): Boolean {
        if (itemCount == 0) return false

        cancelTimers()
        phase = WheelPhase.Active
        fingerYDp = 0f
        scrollBaseDp = restingScrollDp
        targetScrollDp = restingScrollDp
        scrollDp = restingScrollDp
        velocityDpPerSec = 0f
        snapped = true
        springActive = false
        activeIndex = indexFor(scrollDp)
        lastFrameMs = nowMs
        startReveal(to = 1f, durationMs = REVEAL_OPEN_MS, nowMs = nowMs)
        return true
    }

    /** Finger moved. [dxDp] and [dyDp] are offsets from the touch-down point. */
    fun onMove(nowMs: Long, dxDp: Float, dyDp: Float) {
        if (phase != WheelPhase.Active) return

        if (abs(dxDp) > DISMISS_DISTANCE_DP) {
            finish(nowMs)
            return
        }

        val effective = if (abs(dyDp) <= DEAD_ZONE_DP) 0f else dyDp - sign(dyDp) * DEAD_ZONE_DP
        if (abs(effective - fingerYDp) <= MOVE_EPSILON_DP) return

        fingerYDp = effective
        updateTarget()
        markListMoved(nowMs)
    }

    /** Finger lifted or the system cancelled the touch. Never launches. */
    fun onRelease(nowMs: Long) {
        if (phase != WheelPhase.Active) return
        finish(nowMs)
    }

    /** Advances animation and timers. Call once per frame while [state] is not idle. */
    fun onFrame(nowMs: Long) {
        val dtSec = ((nowMs - lastFrameMs).coerceAtLeast(0L) / 1000f).coerceAtMost(MAX_FRAME_DT_SEC)
        lastFrameMs = nowMs
        if (phase == WheelPhase.Idle) return

        updateReveal(nowMs)

        if (phase == WheelPhase.Active) {
            if (itemCount == 0) {
                finish(nowMs)
            } else {
                advanceAutoScroll(nowMs, dtSec)
                advanceSnap(nowMs)
                advanceScroll(nowMs, dtSec)
                advanceRing(nowMs)
            }
        }

        if (phase == WheelPhase.Collapsing && revealFinished) {
            phase = WheelPhase.Idle
            reveal = 0f
        }
    }

    /** Returns and clears the events raised since the last call. */
    fun drainEffects(): List<WheelEffect> {
        if (pendingEffects.isEmpty()) return emptyList()
        val drained = pendingEffects.toList()
        pendingEffects.clear()
        return drained
    }

    // ---- Per-frame steps -------------------------------------------------------------------

    /** Past the fine zone the list keeps moving on its own so a long list stays reachable. */
    private fun advanceAutoScroll(nowMs: Long, dtSec: Float) {
        val excess = fingerYDp - fingerYDp.coerceIn(-FINE_ZONE_DP, FINE_ZONE_DP)
        if (excess == 0f) return

        val speed = excess.coerceIn(-MAX_OVERSHOOT_DP, MAX_OVERSHOOT_DP) * AUTO_SCROLL_GAIN
        val slack = slackDp()
        val before = scrollBaseDp
        scrollBaseDp = (scrollBaseDp + speed * dtSec).coerceIn(-slack, maxScrollDp() + slack)
        if (scrollBaseDp != before) {
            updateTarget()
            markListMoved(nowMs)
        }
    }

    /** After 120 ms of stillness, move the target onto the nearest item. */
    private fun advanceSnap(nowMs: Long) {
        if (snapped || !snapTimer.isArmed || snapTimer.elapsedMs(nowMs) < SNAP_IDLE_MS) return

        val snappedTarget = restingFor(targetScrollDp)
        scrollBaseDp += snappedTarget - targetScrollDp
        updateTarget()
        snapTimer.cancel()
        snapped = true
        springActive = true
    }

    private fun advanceScroll(nowMs: Long, dtSec: Float) {
        if (springActive) stepSpring(dtSec) else stepFollow(dtSec)

        val index = indexFor(scrollDp)
        if (index != activeIndex) {
            activeIndex = index
            val snapPending = snapTimer.isArmed
            cancelTimers()
            // Stillness is measured from the last change, so a pending snap restarts instead of being lost.
            if (snapPending) snapTimer.armAt(nowMs)
            pendingEffects += WheelEffect.HapticTick
        }
    }

    /** Exponential ease toward the target; [WheelConfig.friction] sets how tightly it follows. */
    private fun stepFollow(dtSec: Float) {
        val diff = targetScrollDp - scrollDp
        if (abs(diff) <= REST_EPSILON_DP) {
            velocityDpPerSec = 0f
            return
        }
        val before = scrollDp
        val tauSec = SMOOTHING_BASE_SEC - SMOOTHING_FRICTION_SEC * config.friction
        scrollDp = if (abs(diff) < FOLLOW_SNAP_DP) {
            targetScrollDp
        } else {
            scrollDp + diff * (1f - exp(-dtSec / tauSec))
        }
        velocityDpPerSec = if (dtSec > 0f) (scrollDp - before) / dtSec else 0f
    }

    /** Critically damped spring (medium stiffness, no bounce) integrated in fixed sub-steps. */
    private fun stepSpring(dtSec: Float) {
        var remaining = dtSec
        while (remaining > 0f) {
            val h = min(remaining, SPRING_SUBSTEP_SEC)
            val acceleration = -SPRING_STIFFNESS * (scrollDp - targetScrollDp) - SPRING_DAMPING * velocityDpPerSec
            velocityDpPerSec += acceleration * h
            scrollDp += velocityDpPerSec * h
            remaining -= h
        }
        if (abs(targetScrollDp - scrollDp) < SPRING_REST_DP && abs(velocityDpPerSec) < SPRING_REST_VELOCITY) {
            scrollDp = targetScrollDp
            velocityDpPerSec = 0f
        }
    }

    /**
     * The ring only runs while the strip is open, the list is snapped and visually at rest.
     * Rest must last 500 ms before the ring starts, then the ring fills linearly.
     */
    private fun advanceRing(nowMs: Long) {
        val atRest = snapped &&
            reveal >= COMMIT_THRESHOLD &&
            abs(targetScrollDp - scrollDp) < REST_TOLERANCE_DP
        if (!atRest) {
            cancelRingTimers()
            return
        }

        if (!settleTimer.isArmed) settleTimer.armAt(nowMs)
        if (settleTimer.elapsedMs(nowMs) < SETTLE_MS) return

        // Anchor the ring to the settle deadline, not to whichever frame noticed it.
        if (!ringTimer.isArmed) ringTimer.armAt(settleTimer.startMs + SETTLE_MS)
        ringProgress = (ringTimer.elapsedMs(nowMs).toFloat() / config.ringDurationMs).coerceIn(0f, 1f)
        if (ringProgress >= 1f) launch(nowMs)
    }

    // ---- Transitions -----------------------------------------------------------------------

    private fun markListMoved(nowMs: Long) {
        cancelTimers()
        snapped = false
        springActive = false
        snapTimer.armAt(nowMs)
    }

    /** Release or dismiss: remember where to resume and collapse without launching. */
    private fun finish(nowMs: Long) {
        cancelTimers()
        restingScrollDp = restingFor(targetScrollDp)
        beginCollapse(nowMs)
    }

    private fun launch(nowMs: Long) {
        pendingEffects += WheelEffect.Launch(activeIndex)
        cancelTimers()
        restingScrollDp = restingFor(scrollDp)
        beginCollapse(nowMs)
    }

    private fun beginCollapse(nowMs: Long) {
        phase = WheelPhase.Collapsing
        startReveal(to = 0f, durationMs = REVEAL_CLOSE_MS, nowMs = nowMs)
    }

    private fun cancelTimers() {
        snapTimer.cancel()
        cancelRingTimers()
    }

    private fun cancelRingTimers() {
        settleTimer.cancel()
        ringTimer.cancel()
        ringProgress = 0f
    }

    // ---- Reveal ----------------------------------------------------------------------------

    private fun startReveal(to: Float, durationMs: Long, nowMs: Long) {
        revealFrom = reveal
        revealTo = to
        revealStartMs = nowMs
        revealDurationMs = durationMs
        revealFinished = false
    }

    /** Cubic ease-out when opening, cubic ease-in when closing. */
    private fun updateReveal(nowMs: Long) {
        val t = ((nowMs - revealStartMs).toFloat() / revealDurationMs).coerceIn(0f, 1f)
        val eased = if (revealTo >= revealFrom) {
            1f - (1f - t) * (1f - t) * (1f - t)
        } else {
            t * t * t
        }
        reveal = revealFrom + (revealTo - revealFrom) * eased
        revealFinished = t >= 1f
    }

    // ---- Math ------------------------------------------------------------------------------

    private fun updateTarget() {
        val fine = fingerYDp.coerceIn(-FINE_ZONE_DP, FINE_ZONE_DP) * sensitivity()
        targetScrollDp = (scrollBaseDp + fine).coerceIn(0f, maxScrollDp())
    }

    private fun sensitivity() = SENSITIVITY_BASE * config.rollSpeed

    private fun slackDp() = FINE_ZONE_DP * sensitivity()

    private fun maxScrollDp() = max(0f, (itemCount - 1) * PITCH_DP)

    private fun restingFor(positionDp: Float): Float =
        ((positionDp / PITCH_DP).roundToInt() * PITCH_DP).coerceIn(0f, maxScrollDp())

    private fun indexFor(positionDp: Float): Int =
        if (itemCount == 0) 0 else (positionDp / PITCH_DP).roundToInt().coerceIn(0, itemCount - 1)

    private companion object {
        const val DEAD_ZONE_DP = 14f
        const val FINE_ZONE_DP = 100f
        const val DISMISS_DISTANCE_DP = 100f
        const val AUTO_SCROLL_GAIN = 2.5f
        const val MAX_OVERSHOOT_DP = 200f
        const val MOVE_EPSILON_DP = 0.01f

        const val SNAP_IDLE_MS = 120L
        const val SETTLE_MS = 500L
        const val REVEAL_OPEN_MS = 140L
        const val REVEAL_CLOSE_MS = 180L
        const val COMMIT_THRESHOLD = 0.6f
        const val MAX_FRAME_DT_SEC = 0.05f

        const val SENSITIVITY_BASE = 0.6f
        const val SMOOTHING_BASE_SEC = 0.25f
        const val SMOOTHING_FRICTION_SEC = 0.22f
        const val REST_EPSILON_DP = 0.01f
        const val FOLLOW_SNAP_DP = 0.05f
        const val REST_TOLERANCE_DP = 1f

        const val SPRING_STIFFNESS = 400f
        const val SPRING_DAMPING_RATIO = 1f
        const val SPRING_SUBSTEP_SEC = 0.004f
        const val SPRING_REST_DP = 0.01f
        const val SPRING_REST_VELOCITY = 0.5f
        val SPRING_DAMPING = 2f * SPRING_DAMPING_RATIO * sqrt(SPRING_STIFFNESS)
    }
}

/** A cancellable timer expressed as a start timestamp; nothing ticks on its own. */
private class Timer {
    var startMs = 0L
        private set
    var isArmed = false
        private set

    fun armAt(startMs: Long) {
        this.startMs = startMs
        isArmed = true
    }

    fun cancel() {
        isArmed = false
    }

    fun elapsedMs(nowMs: Long): Long = if (isArmed) nowMs - startMs else 0L
}
