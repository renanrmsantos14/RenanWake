package br.renan.renanwake.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.renan.renanwake.history.Wake
import br.renan.renanwake.ui.sourceLabel
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

/** Uma linha de registro: hora, quantidade (ou "Emergência") e origem; [trailing] opcional no fim (ex.: excluir). */
@Composable
fun WakeRow(wake: Wake, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    WakeCard(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = Spacing.md, end = if (trailing == null) Spacing.md else Spacing.xs, top = Spacing.sm, bottom = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                wake.time.ifBlank { "--:--" },
                style = MaterialTheme.typography.titleMedium,
                color = WakeColors.Muted,
                modifier = Modifier.widthIn(min = 52.dp),
            )
            Text(
                if (wake.emergency) "Emergência" else "${wake.pushups} flexões",
                style = MaterialTheme.typography.titleLarge,
                color = if (wake.emergency) WakeColors.Red else WakeColors.OnBackground,
                modifier = Modifier.weight(1f),
            )
            if (!wake.emergency) {
                Text(sourceLabel(wake.source), style = MaterialTheme.typography.labelLarge, color = WakeColors.Blue)
            }
            trailing?.invoke()
        }
    }
}
