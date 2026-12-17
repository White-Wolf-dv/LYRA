package com.lyra.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp

object LyraColors {
    val Obsidian = Color(0xFF05070C)
    val SurfaceDark = Color(0xFF0D111C)
    val SurfaceCard = Color(0xFF131827)
    val SurfaceCardElevated = Color(0xFF1A2136)

    val GlassStroke = Color(0x1EFFFFFF)
    val GlassStrokeBright = Color(0x3DFFFFFF)
    val GlassRimBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0x38FFFFFF),
            Color(0x14FFFFFF),
            Color(0x06FFFFFF)
        )
    )

    val CobaltPrimary = Color(0xFF3D6AFF)
    val CobaltBright = Color(0xFF6B92FF)
    val CobaltDeep = Color(0xFF2144CC)
    val CobaltGlow = Color(0x733D6AFF)
    val AuroraViolet = Color(0xFF7C4DFF)

    val TextPrimary = Color(0xFFF7F9FD)
    val TextSecondary = Color(0xFFA6B1CA)
    val TextMuted = Color(0xFF7F8BA6)

    val PositiveGreen = Color(0xFF34D399)
    val DangerRed = Color(0xFFF87171)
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
        letterSpacing = (-0.6).sp,
        textDirection = TextDirection.Content
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
        textDirection = TextDirection.Content
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        textDirection = TextDirection.Content
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        textDirection = TextDirection.Content
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        textDirection = TextDirection.Content
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        textDirection = TextDirection.Content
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
