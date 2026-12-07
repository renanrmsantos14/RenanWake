package br.renan.renanwake.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.renan.renanwake.permissions.PermissionStatus
import br.renan.renanwake.ui.theme.Spacing

/** Lista só o que falta, com o motivo em pt-BR e um botão por permissão. */
@Composable
fun PermissionsCard(
    status: PermissionStatus,
    onRequestCamera: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarms: () -> Unit,
    onOpenFullScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text("Para o alarme funcionar", style = MaterialTheme.typography.titleMedium)
            if (!status.camera) {
                PermissionItem(
                    "Câmera: conta as flexões. O vídeo é analisado no celular e nunca é gravado nem enviado.",
                    "Permitir câmera",
                    onRequestCamera,
                )
            }
            if (!status.notifications) {
                PermissionItem(
                    "Notificações: o alarme tocando aparece como notificação e mantém o som ativo.",
                    "Permitir notificações",
                    onRequestNotifications,
                )
            }
            if (!status.exactAlarms) {
                PermissionItem(
                    "Alarmes exatos: sem isso o Android pode atrasar o alarme.",
                    "Permitir alarmes exatos",
                    onOpenExactAlarms,
                )
            }
            if (!status.fullScreen) {
                PermissionItem(
                    "Tela cheia: abre o desafio sobre a tela de bloqueio quando o alarme toca.",
                    "Permitir tela cheia",
                    onOpenFullScreen,
                )
            }
        }
    }
}

@Composable
private fun PermissionItem(reason: String, action: String, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(reason, style = MaterialTheme.typography.bodyMedium)
        PrimaryButton(text = action, onClick = onClick)
    }
}
