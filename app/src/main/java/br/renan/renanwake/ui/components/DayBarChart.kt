package br.renan.renanwake.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.renan.renanwake.history.DayTotal
import br.renan.renanwake.ui.theme.WakeColors
import java.time.LocalDate

private const val WeekInitials = "STQQSSD"

/**
 * Gráfico de barras de flexões por dia (7 ou 30 dias, em ordem crescente, terminando em [today]).
 * Eixo Y começa em 0 e vai até o maior valor (linha tracejada com rótulo "máx N"). Uma cor para as
 * barras e outra para hoje; dia sem flexões vira um traço na base, não uma barra. Eixo X: inicial do
 * dia da semana (até 7 barras) ou dia do mês a cada 5 barras contadas a partir de hoje.
 */
@Composable
fun DayBarChart(days: List<DayTotal>, today: LocalDate, modifier: Modifier = Modifier) {
    val n = days.size.coerceAtLeast(1)
    val max = days.maxOfOrNull { it.pushups } ?: 0
    val top = max.coerceAtLeast(1)
    val weekly = days.size <= 7
    val best = days.filter { it.pushups > 0 }.maxWithOrNull(compareBy<DayTotal> { it.pushups }.thenBy { it.date })
    val description = buildString {
        append("Gráfico de barras: flexões por dia nos últimos ${days.size} dias. ")
        append("Total ${days.sumOf { it.pushups }}. ")
        append("Hoje ${days.lastOrNull { it.date == today }?.pushups ?: 0}. ")
        if (best != null) append("Melhor dia ${best.pushups} em %02d/%02d.".format(best.date.dayOfMonth, best.date.monthValue))
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.fillMaxWidth().height(168.dp).semantics { contentDescription = description }) {
            Canvas(Modifier.fillMaxSize()) {
                val labelRoom = 20.dp.toPx()
                val baseline = size.height - 1.dp.toPx()
                val plotH = baseline - labelRoom
                val slot = size.width / n
                val barW = slot * if (weekly) 0.56f else 0.62f
                val radius = 4.dp.toPx()
                if (max > 0) {
                    drawLine(
                        color = WakeColors.Outline,
                        start = Offset(0f, labelRoom),
                        end = Offset(size.width, labelRoom),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())),
                    )
                }
                drawLine(WakeColors.Outline, Offset(0f, baseline), Offset(size.width, baseline), strokeWidth = 2.dp.toPx())
                days.forEachIndexed { i, day ->
                    val x = slot * i + (slot - barW) / 2
                    if (day.pushups <= 0) {
                        drawRoundRect(
                            color = WakeColors.Faint,
                            topLeft = Offset(x, baseline - 3.dp.toPx()),
                            size = Size(barW, 3.dp.toPx()),
                            cornerRadius = CornerRadius(1.5.dp.toPx()),
                        )
                    } else {
                        val h = plotH * day.pushups / top
                        // Estende o retângulo abaixo da base e recorta: só as pontas de cima ficam arredondadas.
                        clipRect(bottom = baseline) {
                            drawRoundRect(
                                color = if (day.date == today) WakeColors.Green else WakeColors.Blue,
                                topLeft = Offset(x, baseline - h),
                                size = Size(barW, h + radius),
                                cornerRadius = CornerRadius(radius),
                            )
                        }
                    }
                }
            }
            if (max > 0) {
                Text(
                    "máx $max",
                    style = MaterialTheme.typography.labelMedium,
                    color = WakeColors.Muted,
                    modifier = Modifier.align(Alignment.TopStart).clearAndSetSemantics { },
                )
            }
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
            days.forEachIndexed { i, day ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val label = when {
                        weekly -> WeekInitials[day.date.dayOfWeek.value - 1].toString()
                        (days.size - 1 - i) % 5 == 0 -> day.date.dayOfMonth.toString()
                        else -> null
                    }
                    if (label != null) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (day.date == today) WakeColors.OnBackground else WakeColors.Muted,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(Alignment.CenterHorizontally, unbounded = true),
                        )
                    }
                }
            }
        }
    }
}
