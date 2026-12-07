package br.renan.renanwake.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import br.renan.renanwake.ui.theme.WakeColors

/** Chama desenhada (sem emoji, que muda de aparência entre aparelhos). Apagada quando [lit] é falso. */
@Composable
fun Flame(modifier: Modifier = Modifier, lit: Boolean = true) {
    val outer = if (lit) WakeColors.Orange else WakeColors.Outline
    val inner = if (lit) WakeColors.Yellow else WakeColors.Faint
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun flame(scale: Float, color: Color) {
            val cx = w / 2f
            val bottom = h * 0.98f
            val fw = w * scale
            val fh = h * scale
            val path = Path().apply {
                moveTo(cx, bottom - fh)
                cubicTo(cx + fw * 0.10f, bottom - fh * 0.70f, cx + fw * 0.50f, bottom - fh * 0.55f, cx + fw * 0.42f, bottom - fh * 0.25f)
                cubicTo(cx + fw * 0.36f, bottom - fh * 0.04f, cx + fw * 0.16f, bottom, cx, bottom)
                cubicTo(cx - fw * 0.16f, bottom, cx - fw * 0.36f, bottom - fh * 0.04f, cx - fw * 0.42f, bottom - fh * 0.25f)
                cubicTo(cx - fw * 0.48f, bottom - fh * 0.45f, cx - fw * 0.30f, bottom - fh * 0.55f, cx - fw * 0.24f, bottom - fh * 0.68f)
                cubicTo(cx - fw * 0.16f, bottom - fh * 0.60f, cx - fw * 0.10f, bottom - fh * 0.56f, cx - fw * 0.06f, bottom - fh * 0.58f)
                cubicTo(cx - fw * 0.10f, bottom - fh * 0.76f, cx - fw * 0.06f, bottom - fh * 0.90f, cx, bottom - fh)
                close()
            }
            drawPath(path, color)
        }
        flame(0.98f, outer)
        flame(0.52f, inner)
    }
}
