package br.renan.renanwake.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.renan.renanwake.BuildConfig
import br.renan.renanwake.ui.theme.WakeColors

/** `v0.0.N · dd/mm/aaaa HH:mm`, discreto. Text não consome toques. */
@Composable
fun VersionLabel(modifier: Modifier = Modifier) {
    Text(
        text = "v${BuildConfig.VERSION_NAME} · ${BuildConfig.BUILD_TIME}",
        style = MaterialTheme.typography.labelSmall,
        color = WakeColors.Faint,
        modifier = modifier,
    )
}
