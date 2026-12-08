package br.renan.renanwake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.renan.renanwake.history.StatsUi
import br.renan.renanwake.history.Wake
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors
import java.time.LocalDate

/**
 * Aba Progresso, sem estado próprio. Corpo provisório (totais em texto): gráfico, melhores marcas e
 * histórico com exclusão entram na tarefa 4, mantendo esta assinatura.
 */
@Composable
fun ProgressScreen(
    stats: StatsUi,
    wakes: List<Wake>,
    today: LocalDate,
    onDelete: (Wake) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text("PROGRESSO", style = MaterialTheme.typography.labelMedium, color = WakeColors.Muted)
        Text("Hoje: ${stats.today}", style = MaterialTheme.typography.bodyLarge, color = WakeColors.OnBackground)
        Text("Semana: ${stats.week}", style = MaterialTheme.typography.bodyLarge, color = WakeColors.OnBackground)
        Text("Mês: ${stats.month}", style = MaterialTheme.typography.bodyLarge, color = WakeColors.OnBackground)
        Text("Total: ${stats.total}", style = MaterialTheme.typography.bodyLarge, color = WakeColors.OnBackground)
    }
}
