package br.renan.renanwake.pose

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.exp
import kotlin.math.hypot

/** Ponto de pose em coordenadas de imagem (y cresce para baixo). */
data class Point(val x: Float, val y: Float, val confidence: Float)

/** Um quadro de pose. Pontos ausentes ou com baixa confiança podem vir nulos. */
data class PoseFrame(
    val timestampMs: Long,
    val nose: Point?,
    val leftShoulder: Point?,
    val rightShoulder: Point?,
    val leftElbow: Point?,
    val rightElbow: Point?,
    val leftWrist: Point?,
    val rightWrist: Point?,
)

enum class PushupPhase { CALIBRATING, UP, DOWN, NO_BODY }

/** O que aconteceu com a última tentativa de flexão. */
enum class RepEvent { COUNTED, SHALLOW, PHONE_MOVED, TOO_FAST, BODY_LOST }

/** Partes do corpo que o contador está enxergando neste quadro. */
data class BodySeen(val shoulders: Boolean, val elbows: Boolean, val wrists: Boolean) {
    companion object {
        val NONE = BodySeen(shoulders = false, elbows = false, wrists = false)
    }
}

data class CounterState(
    val reps: Int,
    val target: Int,
    val phase: PushupPhase,
    val done: Boolean,
    val hint: String?,
    /** Profundidade da descida: 0 = em cima, 1 = fundo exigido para contar. */
    val depth: Float = 0f,
    /** Ângulo médio dos cotovelos em graus, quando visíveis. */
    val elbowDeg: Float? = null,
    val seen: BodySeen = BodySeen.NONE,
    /** Progresso da calibração, de 0 a 1. */
    val calibration: Float = 0f,
    /** Último evento de repetição; [eventSeq] sobe a cada evento novo. */
    val event: RepEvent? = null,
    val eventSeq: Int = 0,
)

/**
 * Conta flexões com o celular apoiado no chão, à frente ou ao lado do usuário (câmera frontal).
 *
 * Sinal = (y dos pulsos − y dos ombros) / escala, sobre pontos suavizados (EMA). De frente a escala é
 * a largura dos ombros e valem os dois braços; de lado os ombros se sobrepõem, então a escala passa a
 * ser [Config.armScale] × comprimento do braço mais visível, e só esse braço é usado.
 * É invariante a translação, então chacoalhar o celular (todos os pontos juntos) não muda o sinal.
 * Uma repetição exige: sinal abaixo de [Config.downRatio] da base com cotovelo < [Config.maxElbowDownDeg]
 * quando visível, ou sinal abaixo de [Config.deepRatio] com qualquer cotovelo (quem desce com o cotovelo
 * junto do corpo aponta o braço para a câmera e o ângulo em 2D quase não fecha), pulsos quase parados, ombros descendo de fato, volta "em cima" e duração mínima
 * de [Config.minRepMs]. "Em cima" com cotovelos visíveis = cotovelo ≥ [Config.minUpElbowDeg] e sinal
 * ≥ [Config.upRatioWithElbow]; sem cotovelos = sinal ≥ [Config.upRatio]. Em vídeos reais, quem para
 * com o cotovelo quase esticado fica em ~80% da base, e meia-flexão chega a 80–88% com cotovelo
 * em 116–126°: só o cotovelo separa os dois casos.
 */
class PushupCounter(val target: Int, private val config: Config = Config()) {

    data class Config(
        val minConfidence: Float = 0.5f,
        val calibrationMs: Long = 1500,
        /** Desvio relativo máximo do sinal em relação à média durante a calibração. */
        val calibrationTolerance: Float = 0.10f,
        /** Sinal mínimo plausível com os braços esticados (em larguras de ombro). */
        val minBaseline: Float = 0.3f,
        val straightArmDeg: Float = 150f,
        val downRatio: Float = 0.55f,
        /** Limiar de subida quando os cotovelos não aparecem. */
        val upRatio: Float = 0.85f,
        /** Com cotovelos visíveis: ângulo mínimo para considerar o braço esticado em cima. */
        val minUpElbowDeg: Float = 140f,
        /** Com cotovelos visíveis: sinal mínimo (fração da base) para considerar em cima. */
        val upRatioWithElbow: Float = 0.70f,
        val maxElbowDownDeg: Float = 110f,
        /** Sinal (fração da base) que já prova a descida sozinho, sem depender do ângulo do cotovelo. */
        val deepRatio: Float = 0.40f,
        val minRepMs: Long = 300,
        val smoothingTauMs: Float = 60f,
        /** Deslocamento máximo dos pulsos durante a repetição, em larguras de ombro. */
        val maxWristDrift: Float = 0.25f,
        /** Fração mínima da queda do sinal que deve vir da descida dos ombros. */
        val minShoulderShare: Float = 0.5f,
        /** Falhas de detecção até este tempo não interrompem a contagem. */
        val dropoutGraceMs: Long = 300,
        /** Mesma tolerância, mas no fundo da flexão, onde o corpo costuma encobrir uma das mãos. */
        val downGraceMs: Long = 800,
        /** De lado, escala do sinal = esta fração do comprimento do braço (≈ largura dos ombros de frente). */
        val armScale: Float = 0.5f,
        /** Profundidade mínima de uma descida para avisar "não contou" (abaixo disso é só ruído). */
        val minAttemptDepth: Float = 0.4f,
        /** Com cotovelos visíveis, só é tentativa de flexão se eles dobrarem abaixo deste ângulo. */
        val attemptElbowDeg: Float = 150f,
        /**
         * Quadro com largura de ombros fora de [1/x, x] da média recente é falha do detector
         * (em vídeo real ela caiu de 70 px para 2 px num quadro) e conta como sem corpo.
         */
        val maxShoulderJump: Float = 1.6f,
    )

    /** [sw] é a escala do quadro: largura dos ombros de frente, fração do braço de lado. */
    private class Body(val wx: Float, val wy: Float, val sy: Float, val sw: Float, val angle: Float)

    private class Arm(val shoulder: Point, val wrist: Point, val length: Float, val angle: Float, val confidence: Float)

    private class Ref(val wx: Float, val wy: Float, val sy: Float, val sw: Float, val signal: Float)

    init {
        require(target > 0) { "target deve ser maior que zero" }
    }

    private var reps = 0
    private var done = false
    private var phase = PushupPhase.CALIBRATING
    private var hint: String? = HINT_STRAIGHTEN
    private var baseline: Float? = null
    private var lastSeenMs: Long? = null

    // Suavização (EMA)
    private var emaTs = 0L
    private var emaInit = false
    private var eWx = 0f
    private var eWy = 0f
    private var eSy = 0f
    private var eSw = 0f
    private var eAngle = Float.NaN

    // Calibração
    private var calStartMs = 0L
    private var calCount = 0
    private var calSum = 0.0

    // Repetição em andamento
    private var armed = false
    private var top: Ref? = null
    private var descending = false
    private var rejected = false
    private var repStartMs = 0L
    private var maxDrift = 0f
    private var maxDepth = 0f
    private var minElbow = Float.MAX_VALUE

    // Feedback para a tela
    private var depth = 0f
    private var elbowDeg: Float? = null
    private var seen = BodySeen.NONE
    private var calProgress = 0f
    private var event: RepEvent? = null
    private var eventSeq = 0

    val state: CounterState
        get() = CounterState(reps, target, phase, done, hint, depth, elbowDeg, seen, calProgress, event, eventSeq)

    private fun emit(e: RepEvent) {
        event = e
        eventSeq++
    }

    fun onFrame(f: PoseFrame): CounterState {
        if (done) return state
        val ts = f.timestampMs
        seen = BodySeen(
            shoulders = ok(f.leftShoulder) != null && ok(f.rightShoulder) != null,
            elbows = ok(f.leftElbow) != null || ok(f.rightElbow) != null,
            wrists = ok(f.leftWrist) != null || ok(f.rightWrist) != null,
        )
        val raw = extract(f)?.takeUnless { emaInit && (it.sw > eSw * config.maxShoulderJump || it.sw * config.maxShoulderJump < eSw) }
        val last = lastSeenMs

        if (raw == null) {
            if (!withinGrace(ts)) enterNoBody()
            return state
        }

        if (!withinGrace(ts)) resume()
        lastSeenMs = ts
        val b = smooth(raw, ts)
        elbowDeg = b.angle.takeUnless { it.isNaN() }
        val signal = (b.wy - b.sy) / b.sw

        if (phase == PushupPhase.CALIBRATING) calibrate(b, signal, ts) else track(b, signal, ts)
        return state
    }

    private fun withinGrace(ts: Long): Boolean {
        val last = lastSeenMs ?: return false
        val grace = if (phase == PushupPhase.DOWN) config.downGraceMs else config.dropoutGraceMs
        return phase != PushupPhase.NO_BODY && ts - last <= grace
    }

    private fun enterNoBody() {
        if (phase == PushupPhase.DOWN || (descending && wasAttempt())) emit(RepEvent.BODY_LOST)
        phase = PushupPhase.NO_BODY
        hint = when {
            seen.shoulders && !seen.wrists -> HINT_NO_HANDS
            seen.wrists && !seen.shoulders -> HINT_NO_SHOULDERS
            else -> HINT_FRAME
        }
        depth = 0f
        elbowDeg = null
        emaInit = false
        resetCalibration()
        armed = false
        clearRep()
    }

    private fun resume() {
        emaInit = false
        resetCalibration()
        clearRep()
        armed = false
        phase = if (baseline == null) PushupPhase.CALIBRATING else PushupPhase.UP
        hint = HINT_STRAIGHTEN
    }

    private fun calibrate(b: Body, signal: Float, ts: Long) {
        hint = HINT_STRAIGHTEN
        val straight = b.angle.isNaN() || b.angle >= config.straightArmDeg
        if (!straight || signal < config.minBaseline) {
            resetCalibration()
            return
        }
        if (calCount > 0) {
            val mean = (calSum / calCount).toFloat()
            if (abs(signal - mean) / mean > config.calibrationTolerance) resetCalibration()
        }
        if (calCount == 0) calStartMs = ts
        calCount++
        calSum += signal
        calProgress = ((ts - calStartMs).toFloat() / config.calibrationMs).coerceIn(0f, 1f)
        if (ts - calStartMs >= config.calibrationMs) {
            baseline = (calSum / calCount).toFloat()
            phase = PushupPhase.UP
            armed = true
            setTop(b, signal)
            hint = HINT_GO_DOWN
        }
    }

    private fun track(b: Body, signal: Float, ts: Long) {
        val base = baseline ?: return
        depth = ((base - signal) / (base * (1f - config.downRatio))).coerceIn(0f, 1f)
        val isUp = if (b.angle.isNaN()) signal >= base * config.upRatio
        else signal >= base * config.upRatioWithElbow && b.angle >= config.minUpElbowDeg
        val downLevel = base * config.downRatio

        if (!armed) {
            if (isUp) {
                armed = true
                phase = PushupPhase.UP
                setTop(b, signal)
                hint = HINT_GO_DOWN
            } else {
                hint = HINT_STRAIGHTEN
            }
            return
        }

        when (phase) {
            PushupPhase.UP -> {
                if (!descending) {
                    if (isUp) {
                        // Referência = última pose em cima, para não herdar um quadro antigo ou ruim.
                        setTop(b, signal)
                        return
                    }
                    descending = true
                    rejected = false
                    repStartMs = ts
                    maxDrift = 0f
                    maxDepth = 0f
                    minElbow = Float.MAX_VALUE
                }
                updateDrift(b)
                if (depth > maxDepth) maxDepth = depth
                elbowDeg?.let { if (it < minElbow) minElbow = it }
                if (isUp) {
                    // Voltou sem chegar embaixo: flexão rasa ou movimento rejeitado.
                    if (!rejected && wasAttempt()) emit(RepEvent.SHALLOW)
                    clearRep()
                    setTop(b, signal)
                    hint = HINT_GO_DOWN
                    return
                }
                if (rejected) return
                val ref = top ?: return
                if (maxDrift > config.maxWristDrift) {
                    rejected = true
                    hint = HINT_STEADY
                    emit(RepEvent.PHONE_MOVED)
                    return
                }
                val elbowOk = b.angle.isNaN() || b.angle <= config.maxElbowDownDeg
                if ((signal <= downLevel && elbowOk) || signal <= base * config.deepRatio) {
                    val shoulderDescent = (b.sy - ref.sy) / ref.sw
                    val drop = ref.signal - signal
                    if (shoulderDescent >= config.minShoulderShare * drop) {
                        phase = PushupPhase.DOWN
                        hint = HINT_GO_UP
                    } else {
                        rejected = true
                        hint = HINT_STEADY
                        emit(RepEvent.PHONE_MOVED)
                    }
                }
            }
            PushupPhase.DOWN -> {
                updateDrift(b)
                if (!isUp) return
                val steady = maxDrift <= config.maxWristDrift
                val valid = steady && ts - repStartMs >= config.minRepMs
                if (valid) reps++
                emit(if (valid) RepEvent.COUNTED else if (steady) RepEvent.TOO_FAST else RepEvent.PHONE_MOVED)
                phase = PushupPhase.UP
                clearRep()
                setTop(b, signal)
                if (reps >= target) {
                    done = true
                    hint = HINT_DONE
                } else {
                    hint = if (valid) HINT_GO_DOWN else if (steady) HINT_SLOWER else HINT_STEADY
                }
            }
            else -> Unit
        }
    }

    private fun updateDrift(b: Body) {
        val ref = top ?: return
        val d = hypot(b.wx - ref.wx, b.wy - ref.wy) / ref.sw
        if (d > maxDrift) maxDrift = d
    }

    private fun setTop(b: Body, signal: Float) {
        top = Ref(b.wx, b.wy, b.sy, b.sw, signal)
    }

    private fun clearRep() {
        top = null
        descending = false
        rejected = false
        maxDrift = 0f
        maxDepth = 0f
        minElbow = Float.MAX_VALUE
    }

    /** A descida em curso parece uma flexão (e não só o tronco se ajeitando)? */
    private fun wasAttempt(): Boolean =
        maxDepth >= config.minAttemptDepth &&
            (minElbow == Float.MAX_VALUE || minElbow < config.attemptElbowDeg)

    private fun resetCalibration() {
        calCount = 0
        calSum = 0.0
        if (baseline == null) calProgress = 0f
    }

    private fun smooth(r: Body, ts: Long): Body {
        if (!emaInit) {
            eWx = r.wx; eWy = r.wy; eSy = r.sy; eSw = r.sw; eAngle = r.angle
            emaInit = true
        } else {
            val dt = (ts - emaTs).coerceAtLeast(1L).toFloat()
            val a = 1f - exp(-dt / config.smoothingTauMs)
            eWx += a * (r.wx - eWx)
            eWy += a * (r.wy - eWy)
            eSy += a * (r.sy - eSy)
            eSw += a * (r.sw - eSw)
            eAngle = when {
                r.angle.isNaN() -> Float.NaN
                eAngle.isNaN() -> r.angle
                else -> eAngle + a * (r.angle - eAngle)
            }
        }
        emaTs = ts
        return Body(eWx, eWy, eSy, eSw, eAngle)
    }

    private fun ok(p: Point?): Point? = p?.takeIf { it.confidence >= config.minConfidence }

    private fun extract(f: PoseFrame): Body? {
        val ls = ok(f.leftShoulder) ?: return null
        val rs = ok(f.rightShoulder) ?: return null
        val sw = hypot(ls.x - rs.x, ls.y - rs.y)
        val left = arm(ls, f.leftElbow, f.leftWrist)
        val right = arm(rs, f.rightElbow, f.rightWrist)
        val best = listOfNotNull(left, right).maxByOrNull { it.confidence } ?: return null
        val armScale = best.length * config.armScale
        if (maxOf(sw, armScale) < 1e-3f) return null
        if (armScale > sw) {
            // De lado: os ombros se sobrepõem e o braço de trás fica encoberto.
            return Body(best.wrist.x, best.wrist.y, best.shoulder.y, armScale, best.angle)
        }
        if (left == null || right == null) return null
        val angles = listOf(left.angle, right.angle).filter { !it.isNaN() }
        return Body(
            wx = (left.wrist.x + right.wrist.x) / 2f,
            wy = (left.wrist.y + right.wrist.y) / 2f,
            sy = (ls.y + rs.y) / 2f,
            sw = sw,
            angle = if (angles.isEmpty()) Float.NaN else angles.average().toFloat(),
        )
    }

    /** Braço com pulso visível; sem cotovelo visível, o comprimento é a reta ombro–pulso. */
    private fun arm(shoulder: Point, elbow: Point?, wrist: Point?): Arm? {
        val w = ok(wrist) ?: return null
        val e = ok(elbow)
        val length = if (e == null) hypot(shoulder.x - w.x, shoulder.y - w.y)
        else hypot(shoulder.x - e.x, shoulder.y - e.y) + hypot(e.x - w.x, e.y - w.y)
        val angle = if (e == null) Float.NaN else elbowAngle(shoulder, e, w)
        return Arm(shoulder, w, length, angle, w.confidence + (e?.confidence ?: 0f))
    }

    private fun elbowAngle(s: Point, e: Point, w: Point): Float {
        val ax = s.x - e.x
        val ay = s.y - e.y
        val bx = w.x - e.x
        val by = w.y - e.y
        val la = hypot(ax, ay)
        val lb = hypot(bx, by)
        if (la < 1e-6f || lb < 1e-6f) return Float.NaN
        val cos = ((ax * bx + ay * by) / (la * lb)).coerceIn(-1f, 1f)
        return Math.toDegrees(acos(cos).toDouble()).toFloat()
    }

    companion object {
        const val HINT_FRAME = "Enquadre ombros e mãos"
        const val HINT_NO_HANDS = "Não vejo suas mãos"
        const val HINT_NO_SHOULDERS = "Não vejo seus ombros"
        const val HINT_STRAIGHTEN = "Fique com os braços esticados"
        const val HINT_GO_DOWN = "Desça até dobrar os cotovelos"
        const val HINT_GO_UP = "Agora suba"
        const val HINT_STEADY = "Deixe o celular parado no chão"
        const val HINT_SLOWER = "Mais devagar"
        const val HINT_DONE = "Pronto!"
    }
}
