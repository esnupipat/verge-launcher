package com.esnupi.vergelauncher.design

import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.esnupi.vergelauncher.gesture.WheelGeometry
import com.esnupi.vergelauncher.gesture.WheelSide

/** Graphite palette. Overlay colors give the faint glass feel: fill, 1 dp border, top highlight. */
@Immutable
data class VergeColors(
    val background: Color,
    val ink: Color,
    val mute: Color,
    val tile: Color,
    val hairline: Color,
    val accent: Color,
    val overlayFill: Color,
    val overlayBorder: Color,
    val overlayHighlight: Color,
)

val GraphiteColors = VergeColors(
    background = Color(0xFF000000),
    ink = Color(0xFFEDEDEF),
    mute = Color(0xFF8A8A8F),
    tile = Color(0xFF1C1C1E),
    hairline = Color(0xFF2A2A2D),
    accent = Color(0xFF7DB7FF),
    overlayFill = Color.White.copy(alpha = 0.14f),
    overlayBorder = Color.White.copy(alpha = 0.18f),
    overlayHighlight = Color.White.copy(alpha = 0.30f),
)

object VergeDimens {
    // Spacing is an 8 dp grid, with 4 dp for tight pairs.
    val gridTight = 4.dp
    val grid = 8.dp
    val hairline = 1.dp
    val minTouchTarget = 48.dp

    val tileRadius = 13.dp
    val wheelRadius = 28.dp
    val sheetRadius = 22.dp

    // Wheel strip geometry.
    val tileSize = WheelGeometry.TILE_SIZE_DP.dp
    val tilePitch = WheelGeometry.PITCH_DP.dp
    val stripWidth = 220.dp
    val stripEdgeInset = 32.dp
    val stripHiddenOffset = 280.dp

    // Edge handle, and the touch zone around it. The zone is 200 dp tall because Android caps
    // back-gesture exclusion at about 200 dp per edge.
    const val HANDLE_CENTER_FRACTION = 0.63f
    val handleWidth = 3.dp
    val handleHeight = 46.dp
    val handleEdgeInset = 30.dp
    val edgeZoneWidth = 40.dp
    val edgeZoneHeight = 200.dp
}

object VergeShapes {
    val tile: Shape = RoundedCornerShape(VergeDimens.tileRadius)

    /** Bottom sheet: rounded top corners, square against the screen bottom. */
    val sheet: Shape = AbsoluteRoundedCornerShape(
        topLeft = VergeDimens.sheetRadius,
        topRight = VergeDimens.sheetRadius,
    )

    /** Rounded on the corners facing the screen centre, flat against the wheel's own edge. */
    fun wheel(side: WheelSide): Shape = when (side) {
        WheelSide.Right -> AbsoluteRoundedCornerShape(
            topLeft = VergeDimens.wheelRadius,
            bottomLeft = VergeDimens.wheelRadius,
        )
        WheelSide.Left -> AbsoluteRoundedCornerShape(
            topRight = VergeDimens.wheelRadius,
            bottomRight = VergeDimens.wheelRadius,
        )
    }
}
