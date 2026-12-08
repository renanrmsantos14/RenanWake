package br.renan.renanwake.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Lixeira desenhada à mão (tampa, alça e corpo): o projeto não depende de material-icons. */
@Composable
fun TrashIcon(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val w = size.minDimension
        val stroke = Stroke(w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Tampa e alça
        drawLine(color, Offset(w * 0.18f, w * 0.27f), Offset(w * 0.82f, w * 0.27f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.40f, w * 0.27f), Offset(w * 0.40f, w * 0.15f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.40f, w * 0.15f), Offset(w * 0.60f, w * 0.15f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.60f, w * 0.15f), Offset(w * 0.60f, w * 0.27f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        // Corpo
        val body = Path().apply {
            moveTo(w * 0.25f, w * 0.27f)
            lineTo(w * 0.31f, w * 0.84f)
            lineTo(w * 0.69f, w * 0.84f)
            lineTo(w * 0.75f, w * 0.27f)
        }
        drawPath(body, color, style = stroke)
    }
}
