package br.renan.renanwake.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.renan.renanwake.history.Source
import br.renan.renanwake.history.StatsUi
import br.renan.renanwake.history.StreakUi
import br.renan.renanwake.history.Wake
import br.renan.renanwake.ui.components.ButtonTone
import br.renan.renanwake.ui.components.Flame
import br.renan.renanwake.ui.components.PrimaryButton
import br.renan.renanwake.ui.components.UpdateCard
import br.renan.renanwake.ui.components.WakeCard
import br.renan.renanwake.ui.components.WeekRow
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors
import br.renan.renanwake.update.UpdateUi

/** Aba Hoje, sem estado próprio: anel do dia contra a meta, ações, semana da sequência e registros de hoje. */
@Composable
fun HomeScreen(
    stats: StatsUi,
    dailyGoal: Int,
    streak: StreakUi,
    todayWakes: List<Wake>,
    update: UpdateUi?,
    onUpdate: () -> Unit,
    onTrain: () -> Unit,
    onLog: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (update != null) {
            item { UpdateCard(update, onUpdate) }
        }
        item { DayRing(done = stats.today, goal = dailyGoal, modifier = Modifier.fillMaxWidth()) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                PrimaryButton(text = "Treinar agora", onClick = onTrain)
                PrimaryButton(text = "Registrar flexões", onClick = onLog, tone = ButtonTone.Neutral)
            }
        }
        item { StreakCard(streak) }
        item {
            Text(
                "HOJE",
                style = MaterialTheme.typography.labelMedium,
                color = WakeColors.Muted,
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
        if (todayWakes.isEmpty()) {
            item {
                Text(
                    "Nenhuma flexão hoje ainda.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = WakeColors.Muted,
                )
            }
        }
        items(todayWakes) { WakeRowItem(it) }
    }
}

/** Anel do dia: total feito no centro e "de N" embaixo; cheio e verde ao bater a meta. */
@Composable
private fun DayRing(done: Int, goal: Int, modifier: Modifier = Modifier) {
    val reached = done >= goal
    val color = if (reached) WakeColors.Green else WakeColors.Blue
    val fraction = (done.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val description = if (reached) "Meta batida: $done de $goal flexões hoje" else "$done de $goal flexões hoje"
    Box(modifier.padding(vertical = Spacing.sm), contentAlignment = Alignment.Center) {
        Box(Modifier.size(200.dp).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(200.dp)) {
                val stroke = 18.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = WakeColors.SurfaceHigh,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(stroke),
                )
                if (fraction > 0f) {
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Column(Modifier.clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$done", style = MaterialTheme.typography.displayMedium, color = if (reached) color else WakeColors.OnBackground)
                Text(
                    if (reached) "meta batida" else "de $goal",
                    style = MaterialTheme.typography.bodyLarge,
                    color = WakeColors.Muted,
                )
            }
        }
    }
}

/** Uma linha da lista de hoje: hora, quantidade e origem por extenso. */
@Composable
private fun WakeRowItem(wake: Wake) {
    WakeCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                wake.time.ifBlank { "--:--" },
                style = MaterialTheme.typography.titleMedium,
                color = WakeColors.Muted,
                modifier = Modifier.widthIn(min = 52.dp),
            )
            Text(
                if (wake.emergency) "Emergência" else "${wake.pushups} flexões",
                style = MaterialTheme.typography.titleLarge,
                color = if (wake.emergency) WakeColors.Red else WakeColors.OnBackground,
                modifier = Modifier.weight(1f),
            )
            if (!wake.emergency) {
                Text(sourceLabel(wake.source), style = MaterialTheme.typography.labelLarge, color = WakeColors.Blue)
            }
        }
    }
}

/** Origem por extenso, usada na lista de hoje. */
internal fun sourceLabel(source: Source): String = when (source) {
    Source.ALARM -> "Alarme"
    Source.TRAINING -> "Treino"
    Source.MANUAL -> "Manual"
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
                            else -> "Treine ou desligue um alarme com flexões para começar."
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
