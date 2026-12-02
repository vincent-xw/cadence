package com.xuewen.cadence.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val CadenceColorScheme = darkColorScheme(
    primary = CadenceColors.AccentCyan,
    onPrimary = CadenceColors.TextOnAccent,
    primaryContainer = CadenceColors.AccentMint,
    onPrimaryContainer = CadenceColors.TextOnAccent,
    secondary = CadenceColors.AccentLime,
    onSecondary = CadenceColors.TextOnAccent,
    background = CadenceColors.Background,
    onBackground = CadenceColors.TextPrimary,
    surface = CadenceColors.Surface,
    onSurface = CadenceColors.TextPrimary,
    surfaceVariant = CadenceColors.SurfaceRaised,
    onSurfaceVariant = CadenceColors.TextSecondary,
    outline = CadenceColors.Border,
    error = CadenceColors.DangerEnd,
)

private val CadenceTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 118.sp,
        lineHeight = 118.sp,
        letterSpacing = (-4).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.4.sp,
    ),
)

@Composable
fun CadenceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CadenceColorScheme,
        typography = CadenceTypography,
        content = content,
    )
}
