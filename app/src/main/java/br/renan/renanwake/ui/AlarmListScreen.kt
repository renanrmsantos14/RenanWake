package br.renan.renanwake.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.renan.renanwake.ui.components.GearIcon
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.history.StreakUi
import br.renan.renanwake.ui.components.UpdateCard
import br.renan.renanwake.update.UpdateUi
import br.renan.renanwake.permissions.PermissionStatus
import br.renan.renanwake.ui.components.AlarmCard
import br.renan.renanwake.ui.components.Flame
import br.renan.renanwake.ui.components.PermissionsCard
import br.renan.renanwake.ui.components.PrimaryButton
import br.renan.renanwake.ui.components.VersionLabel
import br.renan.renanwake.ui.components.WakeCard
import br.renan.renanwake.ui.components.WeekRow
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

/** Tela sem estado próprio: tudo vem do ViewModel por parâmetros. */
@Composable
fun AlarmListScreen(
    alarms: List<Alarm>,
    streak: StreakUi,
    permissions: PermissionStatus,
    update: UpdateUi?,
    onUpdate: () -> Unit,
    onOpenSettings: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (Alarm) -> Unit,
    onToggle: (Alarm, Boolean) -> Unit,
    onRequestCamera: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarms: () -> Unit,
    onOpenFullScreen: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(WakeColors.Background).safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("RenanWake", style = MaterialTheme.typography.headlineMedium, color = WakeColors.OnBackground)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onOpenSettings) {
                    GearIcon(WakeColors.Muted, Modifier.size(24.dp).semantics { contentDescription = "Configurações" })
                }
                Flame(Modifier.size(24.dp), lit = streak.days > 0)
                Text(
                    "${streak.days}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (streak.days > 0) WakeColors.Orange else WakeColors.Faint,
                )
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (update != null) {
                item { UpdateCard(update, onUpdate) }
            }
            item { StreakCard(streak) }
            if (!permissions.allGranted) {
                item {
                    PermissionsCard(
                        status = permissions,
                        onRequestCamera = onRequestCamera,
                        onRequestNotifications = onRequestNotifications,
                        onOpenExactAlarms = onOpenExactAlarms,
                        onOpenFullScreen = onOpenFullScreen,
                    )
                }
            }
            item {
                Text(
                    "ALARMES",
                    style = MaterialTheme.typography.labelMedium,
                    color = WakeColors.Muted,
                    modifier = Modifier.padding(top = Spacing.sm),
                )
            }
            if (alarms.isEmpty()) {
                item {
                    Text(
                        "Nenhum alarme ainda. Crie o primeiro e acorde fazendo flexões.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = WakeColors.Muted,
                    )
                }
            }
            items(alarms, key = { it.id }) { alarm ->
                AlarmCard(
                    alarm = alarm,
                    onClick = { onOpen(alarm) },
                    onToggle = { onToggle(alarm, it) },
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md).padding(top = Spacing.sm, bottom = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PrimaryButton(text = "Novo alarme", onClick = onAdd)
            VersionLabel()
        }
    }
}

@Composable
private fun StreakCard(streak: StreakUi) {
    WakeCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Flame(Modifier.size(44.dp), lit = streak.days > 0)
                Column {
                    Text(
                        when (streak.days) {
                            0 -> "Sem sequência ainda"
                            1 -> "1 dia seguido"
                            else -> "${streak.days} dias seguidos"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = WakeColors.OnBackground,
                    )
                    Text(
                        when {
                            streak.doneToday -> "Flexões de hoje feitas."
                            streak.days > 0 -> "Faça as flexões de hoje para manter."
                            else -> "Desligue um alarme com flexões para começar."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = WakeColors.Muted,
                    )
                }
            }
            WeekRow(streak.week)
        }
    }
}
