package br.renan.renanwake.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.renan.renanwake.history.Stats
import br.renan.renanwake.history.StatsUi
import br.renan.renanwake.history.Wake
import br.renan.renanwake.ui.components.DayBarChart
import br.renan.renanwake.ui.components.DeleteWakeDialog
import br.renan.renanwake.ui.components.TrashIcon
import br.renan.renanwake.ui.components.WakeCard
import br.renan.renanwake.ui.components.WakeRow
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FullDate = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val ShortDate = DateTimeFormatter.ofPattern("dd/MM")
private val WeekdayNames = listOf("seg", "ter", "qua", "qui", "sex", "sáb", "dom")

/**
 * Aba Progresso: gráfico por dia (7 ou 30 dias), totais, recordes e histórico agrupado por dia com
 * exclusão confirmada. Sem estado de negócio; só o período do gráfico e o registro a excluir ficam aqui.
 * [initialDays] define o período inicial (7 ou 30).
 */
@Composable
fun ProgressScreen(
    stats: StatsUi,
    wakes: List<Wake>,
    today: LocalDate,
    onDelete: (Wake) -> Unit,
    initialDays: Int = 7,
) {
    var days by rememberSaveable { mutableIntStateOf(initialDays) }
    var pending by remember { mutableStateOf<Wake?>(null) }
    val groups = remember(wakes) { Stats.byDay(wakes) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (wakes.isEmpty()) {
            item {
                WakeCard(Modifier.fillMaxWidth()) {
                    Text(
                        "Nenhuma flexão registrada ainda. Treine ou registre na aba Hoje.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = WakeColors.Muted,
                        modifier = Modifier.padding(Spacing.lg),
                    )
                }
            }
            return@LazyColumn
        }
        item { ChartCard(wakes, today, days, onDays = { days = it }) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                TotalCard("Semana", stats.week, Modifier.weight(1f))
                TotalCard("Mês", stats.month, Modifier.weight(1f))
                TotalCard("Total", stats.total, Modifier.weight(1f))
            }
        }
        item { RecordsCard(stats) }
        item {
            Text(
                "HISTÓRICO",
                style = MaterialTheme.typography.labelMedium,
                color = WakeColors.Muted,
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
        groups.forEach { (date, list) ->
            item(key = "dia-$date") {
                Row(
                    Modifier.fillMaxWidth().padding(top = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        dayTitle(date, today),
                        style = MaterialTheme.typography.titleMedium,
                        color = WakeColors.OnBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${list.sumOf { it.pushups }} flexões",
                        style = MaterialTheme.typography.labelLarge,
                        color = WakeColors.Muted,
                    )
                }
            }
            items(list) { wake ->
                // Emergência não se exclui: apagar o registro devolveria a sequência que ela zerou.
                if (wake.emergency) WakeRow(wake) else WakeRow(wake, trailing = { DeleteButton(onClick = { pending = wake }) })
            }
        }
    }

    pending?.let { wake ->
        DeleteWakeDialog(
            wake = wake,
            onConfirm = {
                pending = null
                onDelete(wake)
            },
            onDismiss = { pending = null },
        )
    }
}

/** "Hoje", "Ontem" ou "seg, 07/12". */
private fun dayTitle(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Hoje"
    today.minusDays(1) -> "Ontem"
    else -> "${WeekdayNames[date.dayOfWeek.value - 1]}, ${date.format(ShortDate)}"
}

@Composable
private fun ChartCard(wakes: List<Wake>, today: LocalDate, days: Int, onDays: (Int) -> Unit) {
    val data = remember(wakes, today, days) { Stats.lastDays(wakes, today, days) }
    val total = data.sumOf { it.pushups }
    WakeCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(
                "$total ${if (total == 1) "flexão" else "flexões"} em $days dias",
                style = MaterialTheme.typography.titleLarge,
                color = WakeColors.OnBackground,
            )
            PeriodToggle(days, onDays)
            DayBarChart(data, today)
        }
    }
}

/** Controle segmentado "7 dias / 30 dias", cada lado com 48dp de altura. */
@Composable
private fun PeriodToggle(days: Int, onDays: (Int) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().background(WakeColors.SurfaceHigh, shape).padding(4.dp)) {
        listOf(7, 30).forEach { option ->
            val selected = days == option
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(if (selected) WakeColors.Blue else WakeColors.SurfaceHigh, RoundedCornerShape(9.dp))
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onDays(option) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$option dias",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) WakeColors.OnAccent else WakeColors.Muted,
                )
            }
        }
    }
}

@Composable
private fun TotalCard(label: String, value: Int, modifier: Modifier = Modifier) {
    WakeCard(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Spacing.md, horizontal = Spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text("$value", style = MaterialTheme.typography.headlineSmall, color = WakeColors.OnBackground, maxLines = 1)
            Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = WakeColors.Muted)
        }
    }
}

@Composable
private fun RecordsCard(stats: StatsUi) {
    val best = stats.bestDay
    WakeCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text("RECORDES", style = MaterialTheme.typography.labelMedium, color = WakeColors.Muted)
            RecordLine(
                "Melhor dia",
                if (best == null) "—" else "${best.pushups} · ${best.date.format(FullDate)}",
            )
            RecordLine("Maior série", if (stats.bestSet > 0) "${stats.bestSet} flexões" else "—")
            RecordLine(
                "Maior sequência",
                when (stats.bestStreak) {
                    0 -> "—"
                    1 -> "1 dia"
                    else -> "${stats.bestStreak} dias"
                },
            )
        }
    }
}

@Composable
private fun RecordLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = WakeColors.Muted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium, color = WakeColors.OnBackground)
    }
}

/** Botão de excluir: lixeira em Canvas, alvo de toque de 48dp. */
@Composable
private fun DeleteButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Excluir registro" },
        contentAlignment = Alignment.Center,
    ) {
        TrashIcon(WakeColors.Muted, Modifier.size(24.dp))
    }
}
