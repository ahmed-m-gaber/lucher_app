package com.lucher.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object LucherColors {
    val Black = Color(0xFF000000)
    val SurfaceDark = Color(0xFF121212)
    val SurfaceElevated = Color(0xFF1A1A1A)
    val BorderSubtle = Color(0xFF262626)
    val TextPrimary = Color(0xFFEDEDED)
    val TextSecondary = Color(0xFF8E8E93)
    val TextMuted = Color(0xFF5A5A5E)
    val AccentSoft = Color(0xFFD4D4D8)
    val Danger = Color(0xFFE06C75)
}

private val AmoledDarkColorScheme = darkColorScheme(
    primary = LucherColors.TextPrimary,
    onPrimary = LucherColors.Black,
    secondary = LucherColors.AccentSoft,
    onSecondary = LucherColors.Black,
    background = LucherColors.Black,
    onBackground = LucherColors.TextPrimary,
    surface = LucherColors.SurfaceDark,
    onSurface = LucherColors.TextPrimary,
    surfaceVariant = LucherColors.SurfaceElevated,
    onSurfaceVariant = LucherColors.TextSecondary,
    outline = LucherColors.BorderSubtle,
    error = LucherColors.Danger,
    onError = LucherColors.Black
)

private val LucherTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Light,
        fontSize = 26.sp,
        letterSpacing = (-0.3).sp,
        color = LucherColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        letterSpacing = (-0.2).sp,
        color = LucherColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        color = LucherColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        color = LucherColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = LucherColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = LucherColors.TextSecondary
    )
)

@Composable
fun LucherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AmoledDarkColorScheme,
        typography = LucherTypography,
        content = content
    )
}
