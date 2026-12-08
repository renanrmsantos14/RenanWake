package br.renan.renanwake.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

/** Faixa aceita no lançamento manual. */
val LogPushupsRange = 1..500

/** Diálogo "Registrar flexões": fecha com clique fora e Voltar. [onConfirm] recebe a quantidade já validada. */
@Composable
fun LogPushupsDialog(onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) { LogPushupsCard(onConfirm, onDismiss) }
}

/** Conteúdo do diálogo, separado para aparecer nos prints. */
@Composable
fun LogPushupsCard(onConfirm: (Int) -> Unit, onCancel: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val value = text.toIntOrNull()
    val valid = value != null && value in LogPushupsRange
    WakeCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Registrar flexões", style = MaterialTheme.typography.headlineSmall, color = WakeColors.OnBackground)
            Text(
                "Quantas você fez? Entra no total de hoje e na sequência.",
                style = MaterialTheme.typography.bodyMedium,
                color = WakeColors.Muted,
                textAlign = TextAlign.Center,
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit).take(4) },
                singleLine = true,
                isError = text.isNotEmpty() && !valid,
                placeholder = {
                    Text(
                        "0",
                        style = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
                        color = WakeColors.Faint,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Quantidade de flexões" },
            )
            if (text.isNotEmpty() && !valid) {
                Text(
                    "Digite de ${LogPushupsRange.first} a ${LogPushupsRange.last}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WakeColors.Red,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                listOf(10, 20, 30).forEach { n ->
                    val selected = value == n
                    PressableSurface(
                        onClick = { text = n.toString() },
                        tone = if (selected) ButtonTone.Blue else ButtonTone.Neutral,
                        modifier = Modifier.weight(1f).semantics { contentDescription = "$n flexões" },
                        radius = 12.dp,
                    ) {
                        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "$n",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) WakeColors.OnAccent else WakeColors.OnBackground,
                            )
                        }
                    }
                }
            }
            PrimaryButton(text = "Registrar", onClick = { if (value != null && valid) onConfirm(value) }, enabled = valid)
            TextButton(onClick = onCancel, modifier = Modifier.height(48.dp)) {
                Text("CANCELAR", style = MaterialTheme.typography.labelLarge, color = WakeColors.Muted)
            }
        }
    }
}
