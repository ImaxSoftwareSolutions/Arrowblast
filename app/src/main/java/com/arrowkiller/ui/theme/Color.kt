package com.arrowkiller.ui.theme

import androidx.compose.ui.graphics.Color

val PaperBg = Color(0xFFF3F7FC)
val WarmPaperBg = Color(0xFFF5EBDD)
val GoldenBrown = Color(0xFF1D6CE0)
val WarmGold = Color(0xFFC48A1D)
val WaterBlue = Color(0xFF4DA3E8)
val FadedBeige = Color(0xFFD6E0EB)
val DarkBrown = Color(0xFF1E293B)

val ArrowRed = Color(0xFFE63946)
val ArrowBlue = Color(0xFF1D84E6)
val ArrowAmber = Color(0xFFE99B1A)
val ArrowSlate = Color(0xFF222933)
val ArrowTeal = Color(0xFF1B9AAA)

val ArrowColors = listOf(ArrowRed, ArrowBlue, ArrowAmber, ArrowSlate, ArrowTeal)
val ClassicArrowColors = listOf(
    Color(0xFF1E293B),
    Color(0xFF334155),
    Color(0xFF0F172A),
    Color(0xFF475569),
    Color(0xFF1D4ED8)
)

data class AppThemeColors(
    val name: String,
    val background: Color,
    val cardBg: Color,
    val primary: Color,
    val onBackground: Color,
    val subtitleColor: Color,
    val divider: Color,
    val isDark: Boolean = false
)

object AppThemes {
    val SkyPaper = AppThemeColors(
        name = "Sky Paper",
        background = Color(0xFFF2F7FC),
        cardBg = Color.White,
        primary = Color(0xFF1D6CE0),
        onBackground = Color(0xFF1E293B),
        subtitleColor = Color(0xFF64748B),
        divider = Color(0xFFDCE7F3)
    )
    val EyeComfort = AppThemeColors(
        name = "Eye Comfort",
        background = Color(0xFFF5EBDD),
        cardBg = Color(0xFFFFFBF4),
        primary = Color(0xFFC48A1D),
        onBackground = Color(0xFF4A3B32),
        subtitleColor = Color(0xFF8C735B),
        divider = Color(0xFFE6D7C3)
    )
    val NightInk = AppThemeColors(
        name = "Night Ink",
        background = Color(0xFF111827),
        cardBg = Color(0xFF1E293B),
        primary = Color(0xFF3B82F6),
        onBackground = Color(0xFFF8FAFC),
        subtitleColor = Color(0xFF94A3B8),
        divider = Color(0xFF334155),
        isDark = true
    )
    val SageMint = AppThemeColors(
        name = "Sage Mint",
        background = Color(0xFFEEF7F2),
        cardBg = Color.White,
        primary = Color(0xFF0D9488),
        onBackground = Color(0xFF134E4A),
        subtitleColor = Color(0xFF5F8D85),
        divider = Color(0xFFCDE7DC)
    )
    val BlushRose = AppThemeColors(
        name = "Blush Rose",
        background = Color(0xFFFDF2F6),
        cardBg = Color.White,
        primary = Color(0xFFDB2777),
        onBackground = Color(0xFF500724),
        subtitleColor = Color(0xFF9D4E6D),
        divider = Color(0xFFF8D8E4)
    )
    val GoldenSunset = AppThemeColors(
        name = "Golden Sunset",
        background = Color(0xFFFFF7ED),
        cardBg = Color.White,
        primary = Color(0xFFEA580C),
        onBackground = Color(0xFF431407),
        subtitleColor = Color(0xFF9A3412),
        divider = Color(0xFFFED7AA)
    )
    val DeepOcean = AppThemeColors(
        name = "Deep Ocean",
        background = Color(0xFF0B192C),
        cardBg = Color(0xFF162B49),
        primary = Color(0xFF38BDF8),
        onBackground = Color(0xFFF0F9FF),
        subtitleColor = Color(0xFF7DD3FC),
        divider = Color(0xFF1E3A5F),
        isDark = true
    )

    fun byName(name: String): AppThemeColors = when (name) {
        "Eye Comfort" -> EyeComfort
        "Night Ink" -> NightInk
        "Sage Mint" -> SageMint
        "Blush Rose" -> BlushRose
        "Golden Sunset" -> GoldenSunset
        "Deep Ocean" -> DeepOcean
        else -> SkyPaper
    }
}
