package com.esnupi.vergelauncher.gesture

/** Screen edge that hosts the wheel. [sign] points from the screen centre toward that edge. */
enum class WheelSide(val sign: Float) {
    Left(-1f),
    Right(1f),
}

/**
 * User-tunable wheel settings. The controller reads [rollSpeed], [friction] and [ringDurationMs];
 * [WheelLayout] reads [side] and [visibleApps]. Out-of-range values are clamped by [sanitized].
 */
data class WheelConfig(
    val side: WheelSide = WheelSide.Right,
    val rollSpeed: Float = DEFAULT_ROLL_SPEED,
    val friction: Float = DEFAULT_FRICTION,
    val visibleApps: Int = DEFAULT_VISIBLE_APPS,
    val ringDurationMs: Long = DEFAULT_RING_DURATION_MS,
) {
    fun sanitized(): WheelConfig = copy(
        rollSpeed = rollSpeed.coerceIn(ROLL_SPEED_RANGE),
        friction = friction.coerceIn(FRICTION_RANGE),
        visibleApps = if (visibleApps in VISIBLE_APPS_OPTIONS) visibleApps else DEFAULT_VISIBLE_APPS,
        ringDurationMs = ringDurationMs.coerceIn(RING_DURATION_RANGE_MS),
    )

    companion object {
        const val DEFAULT_ROLL_SPEED = 1f
        const val DEFAULT_FRICTION = 0.5f
        const val DEFAULT_VISIBLE_APPS = 5
        const val DEFAULT_RING_DURATION_MS = 700L

        val ROLL_SPEED_RANGE = 0.5f..2f
        val FRICTION_RANGE = 0f..1f
        val VISIBLE_APPS_OPTIONS = listOf(3, 5, 7)
        val RING_DURATION_RANGE_MS = 300L..1500L
    }
}

/** Geometry shared by the pure gesture math, the layout curve and the design tokens. */
internal object WheelGeometry {
    /** Size of the tile on the target line. */
    const val TILE_SIZE_DP = 44f

    /** Distance between neighbouring tile centres along the list. */
    const val PITCH_DP = 52f
}
