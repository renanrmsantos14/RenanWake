package br.renan.renanwake.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Engrenagem desenhada à mão: o projeto não depende de material-icons. */
@Composable
fun GearIcon(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val c = center
        val w = size.minDimension
        val stroke = w * 0.11f
        drawCircle(color, radius = w * 0.26f, center = c, style = Stroke(stroke))
        repeat(8) { i ->
            val a = i * PI / 4
            val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
            drawLine(color, c + dir * (w * 0.34f), c + dir * (w * 0.46f), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
        }
    }
}
