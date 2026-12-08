package br.renan.renanwake.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.renan.renanwake.history.StreakUi
import br.renan.renanwake.ui.components.BottomTabs
import br.renan.renanwake.ui.components.Flame
import br.renan.renanwake.ui.components.GearIcon
import br.renan.renanwake.ui.components.MainTab
import br.renan.renanwake.ui.components.VersionLabel
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

/** Casca das três abas, sem estado: cabeçalho, conteúdo da aba, versão e barra inferior. */
@Composable
fun MainScaffold(
    tab: MainTab,
    onTab: (MainTab) -> Unit,
    streak: StreakUi,
    onOpenSettings: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(WakeColors.Background).safeDrawingPadding()) {
        AppHeader(streak, onOpenSettings)
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        VersionLabel(Modifier.align(Alignment.CenterHorizontally).padding(vertical = Spacing.xs))
        BottomTabs(selected = tab, onSelect = onTab)
    }
}

/** Cabeçalho comum às abas: nome do app, engrenagem das Configurações e chama com a sequência. */
@Composable
fun AppHeader(streak: StreakUi, onOpenSettings: () -> Unit) {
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
}
