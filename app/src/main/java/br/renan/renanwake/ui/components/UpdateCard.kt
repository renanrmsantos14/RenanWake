package br.renan.renanwake.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.renan.renanwake.update.UpdateUi
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

/** Aviso de versão nova, com o botão que baixa e abre o instalador. */
@Composable
fun UpdateCard(update: UpdateUi, onUpdate: () -> Unit, modifier: Modifier = Modifier) {
    WakeCard(modifier = modifier.fillMaxWidth(), border = WakeColors.Blue) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                "Versão nova: v${update.version}",
                style = MaterialTheme.typography.titleLarge,
                color = WakeColors.OnBackground,
            )
            Text(
                when (update) {
                    is UpdateUi.Available -> "Seus alarmes e a sequência continuam como estão."
                    is UpdateUi.Downloading -> "Baixando… depois o Android pede para confirmar a instalação."
                    is UpdateUi.Failed -> "Não deu para baixar. Confira a internet e tente de novo."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (update is UpdateUi.Failed) WakeColors.Red else WakeColors.Muted,
            )
            PrimaryButton(
                text = when (update) {
                    is UpdateUi.Available -> "Atualizar"
                    is UpdateUi.Downloading -> "Baixando ${(update.progress * 100).toInt()}%"
                    is UpdateUi.Failed -> "Tentar de novo"
                },
                onClick = onUpdate,
                enabled = update !is UpdateUi.Downloading,
                tone = ButtonTone.Blue,
            )
        }
    }
}
