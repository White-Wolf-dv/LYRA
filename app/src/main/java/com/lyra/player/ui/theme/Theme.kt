package com.lyra.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object LyraColors {
    val Obsidian = Color(0xFF06070B)
    val SurfaceDark = Color(0xFF0E111A)
    val SurfaceCard = Color(0xFF131724)
    val SurfaceCardElevated = Color(0xFF191F30)
    val GlassStroke = Color(0x18FFFFFF)
    val GlassStrokeBright = Color(0x2EFFFFFF)

    val CobaltPrimary = Color(0xFF3B66FF)
    val CobaltBright = Color(0xFF5680FF)
    val CobaltDeep = Color(0xFF2347D6)
    val CobaltGlow = Color(0x663B66FF)

    val TextPrimary = Color(0xFFF6F8FC)
    val TextSecondary = Color(0xFF8C96AD)
    val TextMuted = Color(0xFF5B647A)

    val PositiveGreen = Color(0xFF34D399)
    val DangerRed = Color(0xFFEF4444)
}

private val LyraDarkScheme = darkColorScheme(
    primary = LyraColors.CobaltPrimary,
    onPrimary = Color.White,
    secondary = LyraColors.CobaltBright,
    onSecondary = Color.White,
    background = LyraColors.Obsidian,
    onBackground = LyraColors.TextPrimary,
    surface = LyraColors.SurfaceDark,
    onSurface = LyraColors.TextPrimary,
    surfaceVariant = LyraColors.SurfaceCard,
    onSurfaceVariant = LyraColors.TextSecondary,
    outline = LyraColors.GlassStroke
)

private val LyraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun LyraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LyraDarkScheme,
        typography = LyraTypography,
        content = content
    )
}
