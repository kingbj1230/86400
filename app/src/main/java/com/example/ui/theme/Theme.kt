package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AppDarkColorScheme =
  darkColorScheme(
    primary = EmeraldInvest,
    onPrimary = CanvasBlack,
    primaryContainer = EmeraldInvestSurface,
    onPrimaryContainer = EmeraldInvestMuted,
    secondary = SlateNeutral,
    onSecondary = CanvasBlack,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = AmberWarning,
    error = CrimsonConsume,
    onError = TextPrimary,
    errorContainer = CrimsonConsumeSurface,
    onErrorContainer = CrimsonConsumeMuted,
    background = CanvasBlack,
    onBackground = TextPrimary,
    surface = SurfaceCharcoal,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderHairline,
    outlineVariant = SurfaceSubtle,
  )

@Composable
fun TimeAssetTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = AppDarkColorScheme,
    typography = Typography,
    content = content,
  )
}
