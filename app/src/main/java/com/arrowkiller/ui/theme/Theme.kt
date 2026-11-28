package com.arrowkiller.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalAppThemeColors = staticCompositionLocalOf { AppThemes.SkyPaper }

@Composable
fun ArrowKillerTheme(
    themeName: String = "Sky Paper",
    content: @Composable () -> Unit
) {
    val palette = AppThemes.byName(themeName)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            background = palette.background,
            surface = palette.cardBg,
            onPrimary = Color.White,
            onBackground = palette.onBackground,
            onSurface = palette.onBackground
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            background = palette.background,
            surface = palette.cardBg,
            onPrimary = Color.White,
            onBackground = palette.onBackground,
            onSurface = palette.onBackground
        )
    }

    CompositionLocalProvider(LocalAppThemeColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
