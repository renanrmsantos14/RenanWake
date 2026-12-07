package br.renan.renanwake.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import br.renan.renanwake.pose.Point
import br.renan.renanwake.ring.PoseUi
import kotlin.math.min

private const val MIN_CONFIDENCE = 0.5f

/**
 * Esqueleto por cima do preview, na cor do estado atual ([color]). O preview da câmera frontal é
 * espelhado, então o x é invertido aqui; a imagem é encaixada com o mesmo FIT_CENTER do PreviewView.
 */
@Composable
fun SkeletonOverlay(pose: PoseUi?, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val p = pose ?: return@Canvas
        val w = p.width.toFloat()
        val h = p.height.toFloat()
        val scale = min(size.width / w, size.height / h)
        val offsetX = (size.width - w * scale) / 2f
        val offsetY = (size.height - h * scale) / 2f
        fun map(point: Point?): Offset? =
            if (point == null || point.confidence < MIN_CONFIDENCE) null
            else Offset(offsetX + (w - point.x) * scale, offsetY + point.y * scale)

        val f = p.frame
        val ls = map(f.leftShoulder)
        val rs = map(f.rightShoulder)
        val le = map(f.leftElbow)
        val re = map(f.rightElbow)
        val lw = map(f.leftWrist)
        val rw = map(f.rightWrist)
        val nose = map(f.nose)
        val stroke = 6.dp.toPx()
        fun line(a: Offset?, b: Offset?) {
            if (a != null && b != null) drawLine(color, a, b, strokeWidth = stroke, cap = StrokeCap.Round)
        }
        line(ls, rs)
        line(ls, le)
        line(le, lw)
        line(rs, re)
        line(re, rw)
        listOf(ls, rs, le, re, lw, rw, nose).forEach { dot ->
            if (dot != null) {
                drawCircle(color, radius = 9.dp.toPx(), center = dot)
                drawCircle(Color.White, radius = 4.dp.toPx(), center = dot)
            }
        }
    }
}
