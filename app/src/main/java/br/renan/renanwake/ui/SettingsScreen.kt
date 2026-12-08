package br.renan.renanwake.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import br.renan.renanwake.pose.Rigor
import br.renan.renanwake.settings.Settings
import br.renan.renanwake.ui.components.ButtonTone
import br.renan.renanwake.ui.components.PressableSurface
import br.renan.renanwake.ui.components.PrimaryButton
import br.renan.renanwake.ui.components.WakeCard
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

/** Qual confirmação está aberta. */
private enum class Confirm { RESTORE, CLEAR_DIAGNOSTICS }

/** Tela de Configurações, sem estado próprio além do diálogo de confirmação aberto. */
@Composable
fun SettingsScreen(
    settings: Settings,
    diagnosticsCount: Int,
    updateMessage: String?,
    onChange: (Settings) -> Unit,
    onShareDiagnostics: () -> Unit,
    onClearDiagnostics: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCheckUpdate: () -> Unit,
    onBack: () -> Unit,
) {
    var confirm by rememberSaveable { mutableStateOf<Confirm?>(null) }

    Column(Modifier.fillMaxSize().background(WakeColors.Background).safeDrawingPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Voltar" },
            ) {
                Text("←", style = MaterialTheme.typography.headlineMedium, color = WakeColors.OnBackground)
            }
            Text("Configurações", style = MaterialTheme.typography.titleLarge, color = WakeColors.OnBackground)
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Group("Detecção") {
                Text("Rigor da contagem", style = MaterialTheme.typography.bodyLarge, color = WakeColors.OnBackground)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Rigor.entries.forEach { rigor ->
                        val selected = rigor == settings.rigor
                        PressableSurface(
                            onClick = { onChange(settings.copy(rigor = rigor)) },
                            tone = if (selected) ButtonTone.Blue else ButtonTone.Neutral,
                            modifier = Modifier.weight(1f),
                            radius = 12.dp,
                        ) {
                            Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    rigor.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) WakeColors.OnAccent else WakeColors.OnBackground,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Text(settings.rigor.description, style = MaterialTheme.typography.bodyMedium, color = WakeColors.Muted)
                SwitchRow("Bipes de cada etapa", settings.beep) { onChange(settings.copy(beep = it)) }
                SwitchRow("Falar os comandos", settings.voice) { onChange(settings.copy(voice = it)) }
            }
            Group("Alarme") {
                SwitchRow("Volume crescente", settings.risingVolume) { onChange(settings.copy(risingVolume = it)) }
                SwitchRow("Vibração", settings.vibration) { onChange(settings.copy(vibration = it)) }
            }
            Group("Emergência") {
                SwitchRow("Permitir saída de emergência", settings.emergencyEnabled) {
                    onChange(settings.copy(emergencyEnabled = it))
                }
                Stepper(
                    label = "Número de contas",
                    value = settings.emergencyProblems,
                    range = Settings.EMERGENCY_PROBLEMS_RANGE,
                    enabled = settings.emergencyEnabled,
                ) { onChange(settings.copy(emergencyProblems = it)) }
            }
            Group("Geral") {
                Stepper(
                    label = "Flexões padrão",
                    value = settings.defaultPushups,
                    range = Settings.PUSHUPS_RANGE,
                ) { onChange(settings.copy(defaultPushups = it)) }
                Stepper(
                    label = "Meta diária",
                    value = settings.dailyGoal,
                    range = Settings.DAILY_GOAL_RANGE,
                    step = 5,
                ) { onChange(settings.copy(dailyGoal = it)) }
                PrimaryButton("Exportar backup", onExportBackup, tone = ButtonTone.Neutral)
                PrimaryButton("Restaurar backup", { confirm = Confirm.RESTORE }, tone = ButtonTone.Neutral)
                PrimaryButton("Procurar atualização", onCheckUpdate, tone = ButtonTone.Neutral)
                if (updateMessage != null) {
                    Text(updateMessage, style = MaterialTheme.typography.bodyMedium, color = WakeColors.Muted)
                }
            }
            Group("Diagnóstico") {
                SwitchRow("Gravar diagnóstico", settings.diagnostics) { onChange(settings.copy(diagnostics = it)) }
                Text(
                    "Grava só números das poses, sem imagem",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WakeColors.Muted,
                )
                Text(
                    if (diagnosticsCount == 1) "1 gravação" else "$diagnosticsCount gravações",
                    style = MaterialTheme.typography.bodyLarge,
                    color = WakeColors.OnBackground,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    PrimaryButton(
                        "Compartilhar",
                        onShareDiagnostics,
                        modifier = Modifier.weight(1f),
                        enabled = diagnosticsCount > 0,
                        tone = ButtonTone.Blue,
                    )
                    PrimaryButton(
                        "Apagar",
                        { confirm = Confirm.CLEAR_DIAGNOSTICS },
                        modifier = Modifier.weight(1f),
                        enabled = diagnosticsCount > 0,
                        tone = ButtonTone.Red,
                    )
                }
            }
            Box(Modifier.height(Spacing.sm))
        }
    }

    when (confirm) {
        Confirm.RESTORE -> ConfirmDialog(
            title = "Restaurar backup?",
            text = "Substitui alarmes, histórico e configurações deste aparelho.",
            action = "Restaurar",
            onConfirm = { confirm = null; onImportBackup() },
            onDismiss = { confirm = null },
        )
        Confirm.CLEAR_DIAGNOSTICS -> ConfirmDialog(
            title = "Apagar diagnóstico?",
            text = "Apaga as $diagnosticsCount gravações deste aparelho.",
            action = "Apagar",
            onConfirm = { confirm = null; onClearDiagnostics() },
            onDismiss = { confirm = null },
        )
        null -> Unit
    }
}

@Composable
private fun ConfirmDialog(title: String, text: String, action: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WakeColors.SurfaceHigh,
        title = { Text(title, color = WakeColors.OnBackground) },
        text = { Text(text, color = WakeColors.Muted) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(action.uppercase(), style = MaterialTheme.typography.labelLarge, color = WakeColors.Red)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("CANCELAR", style = MaterialTheme.typography.labelLarge, color = WakeColors.Muted)
            }
        },
    )
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = WakeColors.Muted)
        WakeCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                content()
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = WakeColors.OnBackground,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WakeColors.OnAccent,
                checkedTrackColor = WakeColors.Green,
                uncheckedThumbColor = WakeColors.Muted,
                uncheckedTrackColor = WakeColors.SurfaceHigh,
                uncheckedBorderColor = WakeColors.Outline,
            ),
        )
    }
}

@Composable
private fun Stepper(
    label: String,
    value: Int,
    range: IntRange,
    enabled: Boolean = true,
    step: Int = 1,
    onValue: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) WakeColors.OnBackground else WakeColors.Faint,
            modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StepButton("−", "Diminuir", enabled && value > range.first) { onValue((value - step).coerceAtLeast(range.first)) }
            Text(
                "$value",
                style = MaterialTheme.typography.titleLarge,
                color = if (enabled) WakeColors.Blue else WakeColors.Faint,
                modifier = Modifier.widthIn(min = 32.dp),
            )
            StepButton("+", "Aumentar", enabled && value < range.last) { onValue((value + step).coerceAtMost(range.last)) }
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    PressableSurface(
        onClick = onClick,
        tone = ButtonTone.Neutral,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = description },
        radius = 12.dp,
    ) {
        Box(Modifier.size(width = 52.dp, height = 48.dp), contentAlignment = Alignment.Center) {
            Text(
                symbol,
                style = MaterialTheme.typography.headlineMedium,
                color = if (enabled) WakeColors.OnBackground else WakeColors.Faint,
            )
        }
    }
}
