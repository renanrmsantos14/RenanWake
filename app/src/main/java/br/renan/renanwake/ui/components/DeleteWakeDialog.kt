package br.renan.renanwake.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import br.renan.renanwake.history.Wake
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors
import java.time.format.DateTimeFormatter

private val DateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Confirmação de exclusão: fecha com clique fora e Voltar; [onConfirm] só ao tocar em "Excluir". */
@Composable
fun DeleteWakeDialog(wake: Wake, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) { DeleteWakeCard(wake, onConfirm, onDismiss) }
}

/** Conteúdo da confirmação, separado do diálogo para aparecer nos prints. */
@Composable
fun DeleteWakeCard(wake: Wake, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val what = if (wake.emergency) "Emergência" else "${wake.pushups} flexões"
    val whenText = (if (wake.time.isBlank()) "" else "às ${wake.time} ") + "de ${wake.date.format(DateFormat)}"
    WakeCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Excluir este registro?", style = MaterialTheme.typography.headlineSmall, color = WakeColors.OnBackground, textAlign = TextAlign.Center)
            Text(
                "$what, $whenText.",
                style = MaterialTheme.typography.bodyLarge,
                color = WakeColors.OnBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                if (wake.emergency) {
                    "Excluir uma Emergência pode devolver a sequência anterior. Os totais são recalculados."
                } else {
                    "Os totais e a sequência são recalculados."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = WakeColors.Muted,
                textAlign = TextAlign.Center,
            )
            PrimaryButton(text = "Excluir", onClick = onConfirm, tone = ButtonTone.Red)
            TextButton(onClick = onCancel, modifier = Modifier.height(48.dp)) {
                Text("CANCELAR", style = MaterialTheme.typography.labelLarge, color = WakeColors.Muted)
            }
        }
    }
}
