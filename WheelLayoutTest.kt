package com.esnupi.vergelauncher.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WheelLayoutTest {

    private fun layout(scrollDp: Float, itemCount: Int = 12, config: WheelConfig = WheelConfig()) =
        WheelLayout.visibleItems(scrollDp, itemCount, config)

    @Test
    fun `the item on the target line is full size, opaque and labelled`() {
        val target = layout(scrollDp = 52f * 5).first { it.index == 5 }
        assertEquals(0f, target.offsetFromTargetDp, 0f)
        assertEquals(1f, target.scale, 0f)
        assertEquals(1f, target.alpha, 0f)
        assertEquals(1f, target.labelAlpha, 0f)
        assertEquals(0f, target.arcOffsetDp, 0f)
    }

    @Test
    fun `a neighbour shrinks to 85 percent and fades to 65 percent`() {
        val neighbour = layout(scrollDp = 52f * 5).first { it.index == 6 }
        assertEquals(52f, neighbour.offsetFromTargetDp, 0.001f)
        assertEquals(0.85f, neighbour.scale, 0.001f)
        assertEquals(0.65f, neighbour.alpha, 0.001f)
        assertEquals(0f, neighbour.labelAlpha, 0f)
    }

    @Test
    fun `the second neighbour is 70 percent size and 40 percent opaque`() {
        val far = layout(scrollDp = 52f * 5).first { it.index == 7 }
        assertEquals(0.7f, far.scale, 0.001f)
        assertEquals(0.4f, far.alpha, 0.001f)
    }

    @Test
    fun `arc offset bends toward the wheel side`() {
        val right = layout(52f * 5).first { it.index == 6 }.arcOffsetDp
        val left = layout(52f * 5, config = WheelConfig(side = WheelSide.Left)).first { it.index == 6 }.arcOffsetDp
        assertEquals((1f - 0.85f) * 22f + 0.9f, right, 0.001f)
        assertEquals(-right, left, 0.001f)
    }

    @Test
    fun `visible app count sets how many items are drawn`() {
        fun count(visible: Int) = layout(52f * 5, config = WheelConfig(visibleApps = visible)).size
        assertEquals(3, count(3))
        assertEquals(5, count(5))
        assertEquals(7, count(7))
    }

    @Test
    fun `items near the edge of the window fade out`() {
        // Halfway between items 0 and 1 with 5 visible: item 3 is 2.5 items away.
        val edge = layout(scrollDp = 26f).first { it.index == 3 }
        assertEquals(0.4f * 0.5f, edge.alpha, 0.001f)
    }

    @Test
    fun `the list start only shows items that exist`() {
        val indexes = layout(scrollDp = 0f).map { it.index }
        assertEquals(listOf(0, 1, 2), indexes)
    }

    @Test
    fun `the list end only shows items that exist`() {
        val indexes = layout(scrollDp = 52f * 11).map { it.index }
        assertEquals(listOf(9, 10, 11), indexes)
    }

    @Test
    fun `an empty list draws nothing`() {
        assertTrue(layout(scrollDp = 0f, itemCount = 0).isEmpty())
    }
}
