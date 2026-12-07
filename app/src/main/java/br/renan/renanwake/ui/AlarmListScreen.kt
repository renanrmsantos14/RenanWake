package br.renan.renanwake.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.permissions.PermissionStatus
import br.renan.renanwake.ui.components.AlarmCard
import br.renan.renanwake.ui.components.PermissionsCard
import br.renan.renanwake.ui.components.VersionLabel
import br.renan.renanwake.ui.theme.Spacing

/** Tela sem estado próprio: tudo vem do ViewModel por parâmetros. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    alarms: List<Alarm>,
    permissions: PermissionStatus,
    onAdd: () -> Unit,
    onOpen: (Alarm) -> Unit,
    onToggle: (Alarm, Boolean) -> Unit,
    onRequestCamera: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarms: () -> Unit,
    onOpenFullScreen: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { TopAppBar(title = { Text("RenanWake") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAdd) { Text("Novo alarme") }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            LazyColumn(
                contentPadding = PaddingValues(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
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
                if (alarms.isEmpty()) {
                    item {
                        Text(
                            "Nenhum alarme ainda. Toque em Novo alarme.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                // Espaço para o botão flutuante não cobrir o último alarme.
                item { Box(Modifier.padding(bottom = Spacing.xl * 2)) }
            }
            VersionLabel(
                Modifier.align(Alignment.BottomStart).padding(Spacing.sm),
            )
        }
    }
}
