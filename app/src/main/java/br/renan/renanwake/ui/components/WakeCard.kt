package br.renan.renanwake.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.renan.renanwake.ui.theme.WakeColors

private val CardShape = RoundedCornerShape(20.dp)
private val InnerShape = RoundedCornerShape(18.dp)

/** Cartão do app: borda de 2dp e base mais grossa (5dp), como uma peça com relevo. */
@Composable
fun WakeCard(
    modifier: Modifier = Modifier,
    border: Color = WakeColors.Outline,
    fill: Color = WakeColors.Surface,
    content: @Composable () -> Unit,
) {
    Box(modifier.background(border, CardShape)) {
        Box(
            Modifier
                .padding(start = 2.dp, top = 2.dp, end = 2.dp, bottom = 5.dp)
                .background(fill, InnerShape),
        ) {
            content()
        }
    }
}
