package br.renan.renanwake.ring

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.renan.renanwake.ui.components.Flame
import br.renan.renanwake.ui.components.PrimaryButton
import br.renan.renanwake.ui.components.WakeCard
import br.renan.renanwake.ui.components.WeekRow
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

/** Depois da última flexão: a sequência de dias e a semana. Com [DoneUi.dayTotal] é o fim do treino livre. */
@Composable
fun DoneScreen(done: DoneUi, onContinue: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(WakeColors.Background).safeDrawingPadding().padding(Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Centralizado quando cabe; rola quando a fonte do sistema é grande.
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Flame(Modifier.size(132.dp))
                Text("${done.streak.days}", style = MaterialTheme.typography.displayLarge, color = WakeColors.Orange)
                Text(
                    if (done.streak.days == 1) "dia seguido!" else "dias seguidos!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = WakeColors.Orange,
                )
                Text(
                    if (done.dayTotal == null) {
                        "${done.pushups} flexões feitas. Alarme desligado."
                    } else {
                        "${done.pushups} ${if (done.pushups == 1) "flexão" else "flexões"} nesta série."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = WakeColors.Muted,
                    textAlign = TextAlign.Center,
                )
                if (done.dayTotal != null) {
                    Text(
                        "Hoje: ${done.dayTotal} ${if (done.dayTotal == 1) "flexão" else "flexões"}",
                        style = MaterialTheme.typography.titleLarge,
                        color = WakeColors.OnBackground,
                        textAlign = TextAlign.Center,
                    )
                }
                WakeCard(Modifier.padding(top = Spacing.md).fillMaxWidth()) {
                    WeekRow(done.streak.week, Modifier.padding(Spacing.md))
                }
            }
        }
        PrimaryButton(text = "Continuar", onClick = onContinue)
    }
}
