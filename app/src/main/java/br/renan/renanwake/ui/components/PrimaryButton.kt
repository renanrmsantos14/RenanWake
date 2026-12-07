package br.renan.renanwake.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.renan.renanwake.ui.theme.WakeColors

private val Depth = 4.dp

/** Cores de um botão 3D: face, sombra de baixo e texto. */
data class ButtonTone(val face: Color, val shadow: Color, val content: Color) {
    companion object {
        val Green = ButtonTone(WakeColors.Green, WakeColors.GreenShadow, WakeColors.OnAccent)
        val Blue = ButtonTone(WakeColors.Blue, WakeColors.BlueShadow, WakeColors.OnAccent)
        val Red = ButtonTone(WakeColors.Red, WakeColors.RedShadow, WakeColors.OnAccent)
        val Neutral = ButtonTone(WakeColors.SurfaceHigh, WakeColors.Outline, WakeColors.OnBackground)
        val Disabled = ButtonTone(WakeColors.SurfaceHigh, WakeColors.SurfaceHigh, WakeColors.Faint)
    }
}

/**
 * Base dos botões 3D: uma face sobre uma sombra sólida. Ao apertar, a face desce até a sombra.
 */
@Composable
fun PressableSurface(
    onClick: () -> Unit,
    tone: ButtonTone,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    radius: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colors = if (enabled) tone else ButtonTone.Disabled
    val shape = RoundedCornerShape(radius)
    Box(
        modifier
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        // Sombra: ocupa a área toda; a face fica por cima, deslocada quando apertada.
        Box(Modifier.matchParentSize().padding(top = Depth).background(colors.shadow, shape))
        Box(
            modifier = Modifier
                .padding(bottom = Depth)
                .offset(y = if (pressed && enabled) Depth else 0.dp)
                .background(colors.face, shape),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: ButtonTone = ButtonTone.Green,
) {
    PressableSurface(onClick = onClick, tone = tone, modifier = modifier.fillMaxWidth(), enabled = enabled) {
        Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) tone.content else ButtonTone.Disabled.content,
            )
        }
    }
}
