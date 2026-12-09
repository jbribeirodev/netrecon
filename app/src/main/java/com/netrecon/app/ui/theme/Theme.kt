package com.netrecon.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object HackerColors {
    val BgDeep = Color(0xFF0A0E14)
    val SurfaceCard = Color(0xFF101720)
    val SurfaceElevated = Color(0xFF15202D)
    val BorderDim = Color(0xFF1E3242)
    val NeonGreen = Color(0xFF00FF88)
    val NeonCyan = Color(0xFF00E5FF)
    val AmberWarn = Color(0xFFFFB020)
    val RedAlert = Color(0xFFFF3B5C)
    val TextPrimary = Color(0xFFE6F4EF)
    val TextMuted = Color(0xFF7B93A4)
}

private val HackerColorScheme = darkColorScheme(
    primary = HackerColors.NeonGreen,
    onPrimary = HackerColors.BgDeep,
    secondary = HackerColors.NeonCyan,
    onSecondary = HackerColors.BgDeep,
    tertiary = HackerColors.AmberWarn,
    error = HackerColors.RedAlert,
    background = HackerColors.BgDeep,
    onBackground = HackerColors.TextPrimary,
    surface = HackerColors.SurfaceCard,
    onSurface = HackerColors.TextPrimary,
    surfaceVariant = HackerColors.SurfaceElevated,
    onSurfaceVariant = HackerColors.TextMuted,
    outline = HackerColors.BorderDim
)

private val HackerTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 1.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 0.8.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun NetReconTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HackerColorScheme,
        typography = HackerTypography,
        content = content
    )
}
