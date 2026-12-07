package br.renan.renanwake.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.alarm.dayLabel
import br.renan.renanwake.ui.components.PrimaryButton
import br.renan.renanwake.ui.theme.Spacing
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditScreen(
    editor: Editor,
    soundTitle: String,
    onChange: ((Alarm) -> Alarm) -> Unit,
    onPickSound: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val alarm = editor.alarm
    val timeState = rememberTimePickerState(alarm.hour, alarm.minute, is24Hour = true)
    LaunchedEffect(timeState.hour, timeState.minute) {
        onChange { it.copy(hour = timeState.hour, minute = timeState.minute) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (editor.isNew) "Novo alarme" else "Editar alarme") },
                navigationIcon = { TextButton(onClick = onClose) { Text("Cancelar") } },
                actions = {
                    if (!editor.isNew) TextButton(onClick = onDelete) { Text("Excluir") }
                },
            )
        },
    ) { inner ->
        Column(
            modifier = Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState())
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            TimePicker(state = timeState)

            Text("Repetir", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                for (day in 1..7) {
                    FilterChip(
                        selected = day in alarm.days,
                        onClick = {
                            onChange { a ->
                                a.copy(days = if (day in a.days) a.days - day else a.days + day)
                            }
                        },
                        label = { Text(dayLabel(day)) },
                    )
                }
            }
            Text(
                if (alarm.days.isEmpty()) "Sem dias marcados: toca uma vez só." else "Repete nos dias marcados.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("Flexões para desligar: ${alarm.pushups}", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = alarm.pushups.toFloat(),
                onValueChange = { v -> onChange { it.copy(pushups = v.roundToInt()) } },
                valueRange = 1f..50f,
                steps = 48,
            )

            Text("Som", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = onPickSound) { Text(soundTitle) }

            PrimaryButton(text = "Salvar", onClick = onSave)
        }
    }
}
