package com.esnupi.vergelauncher.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.esnupi.vergelauncher.R

/** Geist, bundled in res/font. Light is used only for the clock. */
val GeistFamily = FontFamily(
    Font(R.font.geist_light, FontWeight.Light),
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
)

/** Text styles carry no color; apply [VergeColors] where they are used. */
@Immutable
data class VergeTypography(
    /** 72 sp Light with tabular numerals so the digits never shift as the time changes. */
    val clock: TextStyle,
    val date: TextStyle,
    /** 11 sp Medium, 0.14 em tracking. Callers must uppercase the text; a style cannot. */
    val appLabel: TextStyle,
    val label: TextStyle,
    val body: TextStyle,
    val heading: TextStyle,
)

val GeistTypography = VergeTypography(
    clock = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Light,
        fontSize = 72.sp,
        lineHeight = 80.sp,
        fontFeatureSettings = "tnum",
    ),
    date = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    appLabel = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.14.em,
    ),
    label = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    body = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    heading = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
)
