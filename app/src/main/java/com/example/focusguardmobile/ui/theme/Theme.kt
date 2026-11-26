package com.example.focusguardmobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// The launcher is always dark: a black OLED screen is calmer and saves battery.
// Dynamic (wallpaper-based) colors are disabled on purpose — they add visual noise.
private val OledColorScheme = darkColorScheme(
    primary = TextPrimary,
    onPrimary = OledBlack,
    secondary = AccentGreen,
    onSecondary = OledBlack,
    tertiary = AccentGreen,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = OledBlack,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceRaised,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceRaised,
    secondaryContainer = SurfaceRaised,
    onSecondaryContainer = TextPrimary,
    outline = OutlineDark,
    outlineVariant = OutlineDark,
    error = WarningRed
)

@Composable
fun FocusGuardMobileTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OledColorScheme,
        typography = Typography,
        content = content
    )
}
