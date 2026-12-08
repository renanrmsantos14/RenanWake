package br.renan.renanwake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.ui.components.UpdateCard
import br.renan.renanwake.update.UpdateUi
import br.renan.renanwake.permissions.PermissionStatus
import br.renan.renanwake.ui.components.AlarmCard
import br.renan.renanwake.ui.components.PermissionsCard
import br.renan.renanwake.ui.components.PrimaryButton
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

/** Aba Alarmes, sem estado próprio: tudo vem do ViewModel por parâmetros. O cabeçalho e a barra ficam no [MainScaffold]. */
@Composable
fun AlarmListScreen(
    alarms: List<Alarm>,
    permissions: PermissionStatus,
    update: UpdateUi?,
    onUpdate: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (Alarm) -> Unit,
    onToggle: (Alarm, Boolean) -> Unit,
    onRequestCamera: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarms: () -> Unit,
    onOpenFullScreen: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (update != null) {
                item { UpdateCard(update, onUpdate) }
            }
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
        }
    }
}
