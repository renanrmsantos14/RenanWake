package br.renan.renanwake.ring

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PushupPhase
import br.renan.renanwake.pose.RepEvent
import br.renan.renanwake.ui.components.ButtonTone
import br.renan.renanwake.ui.components.PrimaryButton
import br.renan.renanwake.ui.components.SkeletonOverlay
import br.renan.renanwake.ui.components.WakeCard
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors
import kotlinx.coroutines.delay

private const val EVENT_VISIBLE_MS = 1800L
private val Scrim = Color(0xD90B1418)
private val CameraShape = RoundedCornerShape(22.dp)

private fun Modifier.chip() = background(Scrim, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp)

/** Texto do aviso de cada tentativa: o que contou e, se não contou, por quê. */
fun RepEvent.message(): String = when (this) {
    RepEvent.COUNTED -> "+1 Contou!"
    RepEvent.SHALLOW -> "Não contou: desça mais"
    RepEvent.PHONE_MOVED -> "Não contou: o celular se mexeu"
    RepEvent.TOO_FAST -> "Não contou: rápido demais"
    RepEvent.BODY_LOST -> "Não contou: você saiu do quadro"
}

/**
 * Tela de flexões sem estado próprio. A câmera entra pelo slot [camera]. Tudo o que o detector
 * enxerga aparece por cima dela: partes do corpo, ângulo do cotovelo, profundidade e o resultado
 * de cada tentativa.
 *
 * Com [onFinish] a tela vira treino livre: sem meta (o cabeçalho mostra só o número de flexões), sem
 * Emergência e com o botão "Terminar". Sem ele (alarme) nada muda.
 */
@Composable
fun RingScreen(
    counter: CounterState,
    pose: PoseUi?,
    cameraGranted: Boolean,
    cameraError: String?,
    onRequestCamera: () -> Unit,
    onOpenEmergency: () -> Unit,
    emergencyEnabled: Boolean,
    onFinish: (() -> Unit)? = null,
    camera: @Composable (Modifier) -> Unit,
) {
    // Aviso da última tentativa: aparece a cada novo evento e some sozinho.
    var shownEvent by remember { mutableStateOf(if (counter.eventSeq > 0) counter.event else null) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(counter.eventSeq) {
        if (counter.eventSeq > 0) {
            shownEvent = counter.event
            if (counter.event == RepEvent.COUNTED) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(EVENT_VISIBLE_MS)
            shownEvent = null
        }
    }
    val frameColor by animateColorAsState(
        when (shownEvent) {
            null -> WakeColors.Outline
            RepEvent.COUNTED -> WakeColors.Green
            else -> WakeColors.Red
        },
        label = "moldura",
    )

    Column(
        modifier = Modifier.fillMaxSize().background(WakeColors.BackgroundDeep).safeDrawingPadding()
            .padding(horizontal = Spacing.md, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (onFinish == null) ProgressHeader(counter.reps, counter.target) else FreeHeader(counter.reps)
        Box(
            Modifier.weight(1f).fillMaxWidth().clip(CameraShape).background(Color.Black)
                .border(3.dp, frameColor, CameraShape),
        ) {
            if (cameraGranted) {
                camera(Modifier.fillMaxSize())
                SkeletonOverlay(pose, skeletonColor(counter), Modifier.fillMaxSize())
                SeenChips(counter, Modifier.align(Alignment.TopStart).padding(12.dp))
                DepthMeter(counter.depth, Modifier.align(Alignment.CenterEnd).padding(end = 12.dp))
                RepNumber(counter.reps, Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 16.dp))
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // "+1 Contou!" aparece à parte; o motivo de não contar toma o lugar do comando por ~2 s.
                    if (shownEvent == RepEvent.COUNTED) EventPill(RepEvent.COUNTED)
                    StatusBar(counter, cameraError, notice = shownEvent?.takeIf { it != RepEvent.COUNTED })
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "A câmera conta as flexões",
                        style = MaterialTheme.typography.headlineSmall,
                        color = WakeColors.OnBackground,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "O vídeo é analisado no celular. Nada é gravado nem enviado.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = WakeColors.Muted,
                        textAlign = TextAlign.Center,
                    )
                    PrimaryButton(text = "Permitir câmera", onClick = onRequestCamera, tone = ButtonTone.Blue)
                }
            }
        }
        if (onFinish != null) {
            PrimaryButton(text = "Terminar", onClick = onFinish, tone = ButtonTone.Blue)
        } else if (emergencyEnabled) {
            TextButton(onClick = onOpenEmergency) {
                Text("NÃO POSSO FAZER FLEXÕES", style = MaterialTheme.typography.labelLarge, color = WakeColors.Faint)
            }
        }
    }
}

private fun skeletonColor(counter: CounterState): Color = when {
    counter.phase == PushupPhase.CALIBRATING -> WakeColors.Yellow
    counter.depth >= 1f || counter.phase == PushupPhase.DOWN -> WakeColors.Green
    else -> WakeColors.Blue
}

/** Barra de progresso grossa e "3 / 10". */
@Composable
private fun ProgressHeader(reps: Int, target: Int) {
    val fraction by animateFloatAsState(
        if (target > 0) (reps.toFloat() / target).coerceIn(0f, 1f) else 0f,
        label = "progresso",
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.weight(1f).height(18.dp).clip(CircleShape).background(WakeColors.SurfaceHigh),
        ) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(CircleShape).background(WakeColors.Green),
            ) {
                // Brilho no topo, como nas barras do protótipo.
                Box(
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp).fillMaxWidth().height(4.dp)
                        .clip(CircleShape).background(Color.White.copy(alpha = 0.3f)),
                )
            }
        }
        Text("$reps / $target", style = MaterialTheme.typography.titleLarge, color = WakeColors.OnBackground)
    }
}

/** Cabeçalho do treino livre: sem meta, só quantas flexões já saíram. */
@Composable
private fun FreeHeader(reps: Int) {
    Row(
        Modifier.fillMaxWidth().height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Treino livre", style = MaterialTheme.typography.titleMedium, color = WakeColors.Muted)
        Text(
            if (reps == 1) "1 flexão" else "$reps flexões",
            style = MaterialTheme.typography.titleLarge,
            color = WakeColors.OnBackground,
        )
    }
}

/** O que o detector está vendo agora. */
@Composable
private fun SeenChips(counter: CounterState, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SeenChip("Ombros", counter.seen.shoulders)
        SeenChip("Cotovelos", counter.seen.elbows)
        SeenChip("Mãos", counter.seen.wrists)
        counter.elbowDeg?.let { deg ->
            Text(
                "Cotovelo ${deg.toInt()}°",
                style = MaterialTheme.typography.labelMedium,
                color = WakeColors.OnBackground,
                modifier = Modifier.chip(),
            )
        }
    }
}

@Composable
private fun SeenChip(label: String, seen: Boolean) {
    Row(
        modifier = Modifier.chip(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(10.dp).background(if (seen) WakeColors.Green else WakeColors.Red, CircleShape))
        Text(
            if (seen) label else "$label: não vejo",
            style = MaterialTheme.typography.labelMedium,
            color = if (seen) WakeColors.OnBackground else WakeColors.Red,
        )
    }
}

/** Medidor vertical da descida: enche de cima para baixo e fica verde ao chegar no fundo exigido. */
@Composable
private fun DepthMeter(depth: Float, modifier: Modifier = Modifier) {
    val level by animateFloatAsState(depth.coerceIn(0f, 1f), label = "descida")
    val reached = depth >= 1f
    Column(
        modifier = modifier.background(Scrim, RoundedCornerShape(14.dp)).padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("DESCIDA", style = MaterialTheme.typography.labelSmall, color = WakeColors.Muted)
        Box(Modifier.width(18.dp).height(150.dp).clip(CircleShape).background(WakeColors.SurfaceHigh)) {
            Box(
                Modifier.fillMaxWidth().fillMaxHeight(level).clip(CircleShape)
                    .background(if (reached) WakeColors.Green else WakeColors.Blue),
            )
        }
        Text(
            if (reached) "FUNDO" else "${(level * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = if (reached) WakeColors.Green else WakeColors.OnBackground,
        )
    }
}

/** Número grande de flexões, com um pulo a cada nova contagem. */
@Composable
private fun RepNumber(reps: Int, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(reps) {
        if (reps > 0) {
            scale.snapTo(1.35f)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    Text(
        "$reps",
        style = MaterialTheme.typography.displayLarge,
        color = WakeColors.Green,
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    )
}

@Composable
private fun EventPill(event: RepEvent) {
    val counted = event == RepEvent.COUNTED
    Text(
        event.message(),
        style = MaterialTheme.typography.titleMedium,
        color = if (counted) WakeColors.OnAccent else Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .background(if (counted) WakeColors.Green else WakeColors.Red, CircleShape)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    )
}

private fun CommandTone.color(): Color = when (this) {
    CommandTone.WAIT -> WakeColors.Yellow
    CommandTone.DOWN -> WakeColors.Blue
    CommandTone.UP -> WakeColors.Green
}

/**
 * Comando do momento, grande para ler a 1,5 m: ESPERE, DESÇA, DESÇA MAIS ou SUBA AGORA. Durante a
 * calibração mostra a barra de progresso; [notice] (tentativa que não contou) toma o lugar do comando.
 */
@Composable
private fun StatusBar(counter: CounterState, cameraError: String?, notice: RepEvent?) {
    val calibrating = counter.phase == PushupPhase.CALIBRATING
    val cmd = command(counter)
    val title: String
    val detail: String?
    val color: Color
    when {
        cameraError != null -> {
            title = "CÂMERA"
            detail = cameraError
            color = WakeColors.Red
        }
        notice != null -> {
            title = "NÃO CONTOU"
            detail = notice.message().removePrefix("Não contou: ").replaceFirstChar { it.uppercase() }
            color = WakeColors.Red
        }
        else -> {
            title = cmd.title
            detail = cmd.detail
            color = cmd.tone.color()
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().background(Scrim, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            title,
            // 34sp: "SUBA AGORA" e "DESÇA MAIS" cabem numa linha em tela de 360dp.
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 38.sp),
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
        if (detail != null) {
            Text(
                detail,
                style = MaterialTheme.typography.titleLarge,
                color = WakeColors.OnBackground,
                textAlign = TextAlign.Center,
            )
        }
        if (calibrating && cameraError == null && notice == null) {
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(WakeColors.SurfaceHigh)) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth(counter.calibration.coerceIn(0f, 1f)).clip(CircleShape)
                        .background(WakeColors.Yellow),
                )
            }
        }
    }
}

@Composable
fun EmergencyDialog(
    problem: EmergencyProblem,
    wrong: Boolean,
    solved: Int,
    total: Int,
    streakDays: Int,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) { EmergencyCard(problem, wrong, solved, total, streakDays, onSubmit, onDismiss) }
}

/** Conteúdo do diálogo de Emergência, separado para aparecer nos prints. */
@Composable
fun EmergencyCard(
    problem: EmergencyProblem,
    wrong: Boolean,
    solved: Int,
    total: Int,
    streakDays: Int,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var answer by remember(problem) { mutableStateOf("") }
    WakeCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Emergência", style = MaterialTheme.typography.headlineSmall, color = WakeColors.OnBackground)
            Text(
                "Acerte $total contas seguidas para desligar o alarme sem flexões.",
                style = MaterialTheme.typography.bodyMedium,
                color = WakeColors.Muted,
                textAlign = TextAlign.Center,
            )
            Text(
                when (streakDays) {
                    0 -> "Hoje não conta para a sequência."
                    1 -> "Sua sequência de 1 dia volta a zero."
                    else -> "Sua sequência de $streakDays dias volta a zero."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = WakeColors.Orange,
                textAlign = TextAlign.Center,
            )
            Text("Conta ${solved + 1} de $total", style = MaterialTheme.typography.labelLarge, color = WakeColors.Muted)
            Text(problem.text, style = MaterialTheme.typography.headlineMedium, color = WakeColors.Yellow, maxLines = 1)
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it.filter { c -> c.isDigit() || c == '-' } },
                singleLine = true,
                isError = wrong,
                textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            if (wrong) {
                Text(
                    "Resposta errada. Voltou para a conta 1.",
                    color = WakeColors.Red,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            PrimaryButton(text = "Confirmar", onClick = { onSubmit(answer) }, enabled = answer.isNotBlank())
            TextButton(onClick = onDismiss) {
                Text("VOLTAR ÀS FLEXÕES", style = MaterialTheme.typography.labelLarge, color = WakeColors.Muted)
            }
        }
    }
}
