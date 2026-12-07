package br.renan.renanwake.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val WakeColorScheme = darkColorScheme(
    primary = WakeColors.Primary,
    onPrimary = WakeColors.OnPrimary,
    secondary = WakeColors.Secondary,
    background = WakeColors.Background,
    onBackground = WakeColors.OnBackground,
    surface = WakeColors.Surface,
    onSurface = WakeColors.OnBackground,
    surfaceVariant = WakeColors.SurfaceHigh,
    onSurfaceVariant = WakeColors.OnSurfaceVariant,
    error = WakeColors.Error,
    outline = WakeColors.Outline,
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
