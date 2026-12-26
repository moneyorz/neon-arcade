package com.moneyorz.neonarcade.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NeonBgDeep = Color(0xFF070812)
val NeonBgMid = Color(0xFF0D1024)
val NeonSurface = Color(0xFF131833)
val NeonSurfaceElevated = Color(0xFF1A2044)
val NeonGridLine = Color(0x1400F5FF)

val NeonCyan = Color(0xFF00F5FF)
val NeonPink = Color(0xFFFF2A85)
val NeonLime = Color(0xFF39FF14)
val NeonPurple = Color(0xFFB54BFF)
val NeonAmber = Color(0xFFFFB800)
val NeonOrange = Color(0xFFFF6B00)
val NeonBlue = Color(0xFF3B82F6)
val NeonRed = Color(0xFFFF3B5C)

val NeonTextPrimary = Color(0xFFF4F7FF)
val NeonTextSecondary = Color(0xFF9AA5C4)
val NeonBorderMuted = Color(0x33FFFFFF)

private val NeonDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    secondary = NeonPink,
    tertiary = NeonPurple,
    background = NeonBgDeep,
    surface = NeonSurface,
    surfaceVariant = NeonSurfaceElevated,
    onPrimary = NeonBgDeep,
    onSecondary = NeonTextPrimary,
    onTertiary = NeonTextPrimary,
    onBackground = NeonTextPrimary,
    onSurface = NeonTextPrimary,
    onSurfaceVariant = NeonTextSecondary
)

@Composable
fun NeonArcadeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeonDarkColorScheme,
        content = content
    )
}
