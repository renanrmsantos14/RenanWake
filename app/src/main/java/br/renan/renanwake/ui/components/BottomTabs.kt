package br.renan.renanwake.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.renan.renanwake.ui.theme.WakeColors

/** As três abas do app, na ordem em que aparecem na barra. */
enum class MainTab(val label: String) {
    HOJE("Hoje"),
    PROGRESSO("Progresso"),
    ALARMES("Alarmes"),
}

/** Barra inferior fixa: aba ativa em azul, inativas em cinza; cada aba tem alvo de toque de pelo menos 56dp. */
@Composable
fun BottomTabs(selected: MainTab, onSelect: (MainTab) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().background(WakeColors.Background)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(WakeColors.Outline))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MainTab.entries.forEach { tab ->
                val active = tab == selected
                val color = if (active) WakeColors.Blue else WakeColors.Muted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) })
                        .semantics { contentDescription = "Aba ${tab.label}" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    TabIcon(tab, color, Modifier.size(24.dp))
                    Text(tab.label, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
                }
            }
        }
    }
}

/** Ícone da aba desenhado em Canvas: casa (Hoje), barras (Progresso) e relógio (Alarmes). */
@Composable
private fun TabIcon(tab: MainTab, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.minDimension
        val line = Stroke(w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            MainTab.HOJE -> {
                val roof = Path().apply {
                    moveTo(w * 0.08f, w * 0.50f)
                    lineTo(w * 0.50f, w * 0.12f)
                    lineTo(w * 0.92f, w * 0.50f)
                }
                drawPath(roof, color, style = line)
                val body = Path().apply {
                    moveTo(w * 0.20f, w * 0.44f)
                    lineTo(w * 0.20f, w * 0.88f)
                    lineTo(w * 0.80f, w * 0.88f)
                    lineTo(w * 0.80f, w * 0.44f)
                }
                drawPath(body, color, style = line)
            }
            MainTab.PROGRESSO -> {
                val barW = w * 0.2f
                listOf(0.10f to 0.45f, 0.40f to 0.20f, 0.70f to 0.0f).forEach { (x, top) ->
                    drawRoundRect(
                        color,
                        topLeft = Offset(w * x, w * (0.10f + top)),
                        size = Size(barW, w * (0.80f - top)),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f),
                    )
                }
            }
            MainTab.ALARMES -> {
                drawCircle(color, radius = w * 0.40f, center = center, style = line)
                drawLine(color, center, Offset(center.x, w * 0.26f), strokeWidth = line.width, cap = StrokeCap.Round)
                drawLine(color, center, Offset(w * 0.68f, w * 0.60f), strokeWidth = line.width, cap = StrokeCap.Round)
            }
        }
    }
}
