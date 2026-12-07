package br.renan.renanwake.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.alarm.dayLabel
import br.renan.renanwake.ui.components.ButtonTone
import br.renan.renanwake.ui.components.PressableSurface
import br.renan.renanwake.ui.components.PrimaryButton
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

private const val MIN_PUSHUPS = 1
private const val MAX_PUSHUPS = 50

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
    Column(Modifier.fillMaxSize().background(WakeColors.Background).safeDrawingPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onClose) {
                Text("CANCELAR", style = MaterialTheme.typography.labelLarge, color = WakeColors.Muted)
            }
            Text(
                if (editor.isNew) "Novo alarme" else "Editar alarme",
                style = MaterialTheme.typography.titleLarge,
                color = WakeColors.OnBackground,
            )
            if (editor.isNew) {
                // Mantém o título centralizado quando não há Excluir.
                Box(Modifier.size(width = 96.dp, height = 48.dp))
            } else {
                TextButton(onClick = onDelete) {
                    Text("EXCLUIR", style = MaterialTheme.typography.labelLarge, color = WakeColors.Red)
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // O seletor usa displayLarge para os dígitos; o do app (96sp) não cabe nele.
            MaterialTheme(
                typography = MaterialTheme.typography.copy(
                    displayLarge = MaterialTheme.typography.displayMedium,
                ),
            ) {
                TimePicker(
                    state = timeState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = WakeColors.SurfaceHigh,
                        selectorColor = WakeColors.Green,
                        clockDialSelectedContentColor = WakeColors.OnAccent,
                        clockDialUnselectedContentColor = WakeColors.OnBackground,
                        timeSelectorSelectedContainerColor = WakeColors.Green,
                        timeSelectorSelectedContentColor = WakeColors.OnAccent,
                        timeSelectorUnselectedContainerColor = WakeColors.SurfaceHigh,
                        timeSelectorUnselectedContentColor = WakeColors.OnBackground,
                    ),
                )
            }
            Section("Repetir") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (day in 1..7) {
                        val selected = day in alarm.days
                        PressableSurface(
                            onClick = {
                                onChange { a -> a.copy(days = if (day in a.days) a.days - day else a.days + day) }
                            },
                            tone = if (selected) ButtonTone.Blue else ButtonTone.Neutral,
                            modifier = Modifier.weight(1f),
                            radius = 12.dp,
                        ) {
                            Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    dayLabel(day),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) WakeColors.OnAccent else WakeColors.OnBackground,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Text(
                    if (alarm.days.isEmpty()) "Sem dias marcados: toca uma vez só." else "Repete nos dias marcados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WakeColors.Muted,
                )
            }
            Section("Flexões para desligar") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StepButton("−", enabled = alarm.pushups > MIN_PUSHUPS) {
                        onChange { it.copy(pushups = (it.pushups - 1).coerceAtLeast(MIN_PUSHUPS)) }
                    }
                    Text("${alarm.pushups}", style = MaterialTheme.typography.displayMedium, color = WakeColors.Blue)
                    StepButton("+", enabled = alarm.pushups < MAX_PUSHUPS) {
                        onChange { it.copy(pushups = (it.pushups + 1).coerceAtMost(MAX_PUSHUPS)) }
                    }
                }
            }
            Section("Som") {
                PressableSurface(onClick = onPickSound, tone = ButtonTone.Neutral, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.fillMaxWidth().height(52.dp).padding(horizontal = Spacing.md),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            soundTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = WakeColors.OnBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        PrimaryButton(
            text = "Salvar",
            onClick = onSave,
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = WakeColors.Muted)
        content()
    }
}

@Composable
private fun StepButton(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    PressableSurface(onClick = onClick, tone = ButtonTone.Neutral, enabled = enabled) {
        Box(Modifier.size(width = 72.dp, height = 52.dp), contentAlignment = Alignment.Center) {
            Text(
                symbol,
                style = MaterialTheme.typography.headlineMedium,
                color = if (enabled) WakeColors.OnBackground else WakeColors.Faint,
            )
        }
    }
}
