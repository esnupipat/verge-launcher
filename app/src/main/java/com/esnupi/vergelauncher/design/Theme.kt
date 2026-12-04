package com.esnupi.vergelauncher.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalVergeColors = staticCompositionLocalOf { GraphiteColors }
private val LocalVergeTypography = staticCompositionLocalOf { GeistTypography }

/**
 * Graphite theme. Deliberately independent of Material 3 so no default elevation, shadows or
 * ripples leak in; surfaces opt out of indication explicitly with `indication = null`.
 */
@Composable
fun VergeTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalVergeColors provides GraphiteColors,
        LocalVergeTypography provides GeistTypography,
        content = content,
    )
}

object VergeTheme {
    val colors: VergeColors
        @Composable @ReadOnlyComposable
        get() = LocalVergeColors.current

    val typography: VergeTypography
        @Composable @ReadOnlyComposable
        get() = LocalVergeTypography.current
}
