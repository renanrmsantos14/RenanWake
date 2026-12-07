package br.renan.renanwake.ring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.KeyboardOptions
import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.ui.components.PrimaryButton
import br.renan.renanwake.ui.components.RepCounter
import br.renan.renanwake.ui.components.SkeletonOverlay
import br.renan.renanwake.ui.theme.Spacing

/** Tela de flexões sem estado próprio. A câmera entra pelo slot [camera]. */
@Composable
fun RingScreen(
    counter: CounterState,
    pose: PoseUi?,
    cameraGranted: Boolean,
    cameraError: String?,
    emergencyAvailable: Boolean,
    onRequestCamera: () -> Unit,
    onOpenEmergency: () -> Unit,
    camera: @Composable (Modifier) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RepCounter(reps = counter.reps, target = counter.target)
        Text(
            text = cameraError ?: counter.hint ?: "Faça as flexões de frente para a câmera",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = if (cameraError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (cameraGranted) {
                camera(Modifier.fillMaxSize())
                SkeletonOverlay(pose, Modifier.fillMaxSize())
            } else {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "A câmera conta as flexões. Nada é gravado nem enviado.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    PrimaryButton(
                        text = "Permitir câmera",
                        onClick = onRequestCamera,
                        modifier = Modifier.padding(top = Spacing.md),
                    )
                }
            }
        }
        if (emergencyAvailable) {
            OutlinedButton(onClick = onOpenEmergency, modifier = Modifier.fillMaxWidth()) {
                Text("Emergência")
            }
        }
    }
}

@Composable
fun EmergencyDialog(
    problem: EmergencyProblem,
    wrong: Boolean,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var answer by remember(problem) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Emergência") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("Resolva para desligar o alarme:")
                Text(problem.text, style = MaterialTheme.typography.displayMedium)
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it.filter { c -> c.isDigit() || c == '-' } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                if (wrong) {
                    Text(
                        "Resposta errada. Aqui vai uma conta nova.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSubmit(answer) }) { Text("Confirmar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Voltar") } },
    )
}
