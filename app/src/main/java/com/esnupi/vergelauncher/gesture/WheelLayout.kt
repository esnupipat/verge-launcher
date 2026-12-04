package com.esnupi.vergelauncher.gesture

import com.esnupi.vergelauncher.gesture.WheelGeometry.PITCH_DP
import com.esnupi.vergelauncher.gesture.WheelGeometry.TILE_SIZE_DP
import kotlin.math.abs
import kotlin.math.roundToInt

/** How one list item should be drawn. Distances are dp. */
data class WheelItemVisual(
    val index: Int,
    /** Vertical distance from the target line; positive is below it. */
    val offsetFromTargetDp: Float,
    val scale: Float,
    val alpha: Float,
    /** Opacity of the app name; only items near the target show one. */
    val labelAlpha: Float,
    /** Horizontal shift toward the screen edge that bends the column into a gentle arc. */
    val arcOffsetDp: Float,
)

/** Pure mapping from list position to per-item visuals. No Android or Compose types. */
object WheelLayout {

    fun visibleItems(scrollDp: Float, itemCount: Int, config: WheelConfig): List<WheelItemVisual> {
        if (itemCount <= 0) return emptyList()

        val half = (config.visibleApps - 1) / 2
        val reach = half + 1f
        val center = (scrollDp / PITCH_DP).roundToInt()
        val first = (center - half - 1).coerceAtLeast(0)
        val last = (center + half + 1).coerceAtMost(itemCount - 1)

        val items = ArrayList<WheelItemVisual>()
        for (index in first..last) {
            val offset = index * PITCH_DP - scrollDp
            val d = abs(offset) / PITCH_DP // 0 = on target, 1 = neighbour, 2 = next out
            if (d >= reach) continue

            val scale = maxOf(MIN_SCALE, 1f - SCALE_STEP * d)
            val base = when {
                d <= 1f -> 1f - 0.35f * d
                d <= 2f -> 0.65f - 0.25f * (d - 1f)
                else -> 0.4f
            }
            items += WheelItemVisual(
                index = index,
                offsetFromTargetDp = offset,
                scale = scale,
                alpha = base * (reach - d).coerceIn(0f, 1f),
                labelAlpha = (1f - 2f * d).coerceIn(0f, 1f),
                arcOffsetDp = config.side.sign * ((1f - scale) * TILE_SIZE_DP / 2f + ARC_CURVE * d * d),
            )
        }
        return items
    }

    private const val MIN_SCALE = 0.6f
    private const val SCALE_STEP = 0.15f
    private const val ARC_CURVE = 0.9f
}
