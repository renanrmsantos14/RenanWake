package br.renan.renanwake.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val WakeColorScheme = darkColorScheme(
    primary = WakeColors.Green,
    onPrimary = WakeColors.OnAccent,
    primaryContainer = WakeColors.Green,
    onPrimaryContainer = WakeColors.OnAccent,
    secondary = WakeColors.Blue,
    onSecondary = WakeColors.OnAccent,
    tertiary = WakeColors.Orange,
    tertiaryContainer = WakeColors.SurfaceHigh,
    onTertiaryContainer = WakeColors.OnBackground,
    background = WakeColors.Background,
    onBackground = WakeColors.OnBackground,
    surface = WakeColors.Surface,
    onSurface = WakeColors.OnBackground,
    surfaceVariant = WakeColors.SurfaceHigh,
    onSurfaceVariant = WakeColors.Muted,
    surfaceContainerHighest = WakeColors.SurfaceHigh,
    surfaceContainerHigh = WakeColors.SurfaceHigh,
    surfaceContainer = WakeColors.SurfaceHigh,
    error = WakeColors.Red,
    outline = WakeColors.Outline,
    outlineVariant = WakeColors.Outline,
)

@Composable
fun RenanWakeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WakeColorScheme,
        typography = WakeTypography,
        shapes = WakeShapes,
        content = content,
    )
}
