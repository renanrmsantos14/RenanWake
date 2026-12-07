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

data class CounterState(
    val reps: Int,
    val target: Int,
    val phase: PushupPhase,
    val done: Boolean,
    val hint: String?,
)

/**
 * Conta flexões com o celular apoiado no chão, à frente do usuário (câmera frontal).
 *
 * Sinal = (média y dos pulsos − média y dos ombros) / largura dos ombros, sobre pontos suavizados (EMA).
 * É invariante a translação, então chacoalhar o celular (todos os pontos juntos) não muda o sinal.
 * Uma repetição exige: sinal abaixo de [Config.downRatio] da base (e cotovelo < [Config.maxElbowDownDeg]
 * quando visível), pulsos quase parados, ombros descendo de fato, volta "em cima" e duração mínima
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
        val minRepMs: Long = 300,
        val smoothingTauMs: Float = 60f,
        /** Deslocamento máximo dos pulsos durante a repetição, em larguras de ombro. */
        val maxWristDrift: Float = 0.25f,
        /** Fração mínima da queda do sinal que deve vir da descida dos ombros. */
        val minShoulderShare: Float = 0.5f,
        /** Falhas de detecção até este tempo não interrompem a contagem. */
        val dropoutGraceMs: Long = 300,
        /**
         * Quadro com largura de ombros fora de [1/x, x] da média recente é falha do detector
         * (em vídeo real ela caiu de 70 px para 2 px num quadro) e conta como sem corpo.
         */
        val maxShoulderJump: Float = 1.6f,
    )

    private class Body(val wx: Float, val wy: Float, val sy: Float, val sw: Float, val angle: Float)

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

    val state: CounterState get() = CounterState(reps, target, phase, done, hint)

    fun onFrame(f: PoseFrame): CounterState {
        if (done) return state
        val ts = f.timestampMs
        val raw = extract(f)?.takeUnless { emaInit && (it.sw > eSw * config.maxShoulderJump || it.sw * config.maxShoulderJump < eSw) }
        val last = lastSeenMs

        if (raw == null) {
            val withinGrace = last != null && phase != PushupPhase.NO_BODY && ts - last <= config.dropoutGraceMs
            if (!withinGrace) enterNoBody()
            return state
        }

        if (last == null || phase == PushupPhase.NO_BODY || ts - last > config.dropoutGraceMs) resume()
        lastSeenMs = ts
        val b = smooth(raw, ts)
        val signal = (b.wy - b.sy) / b.sw

        if (phase == PushupPhase.CALIBRATING) calibrate(b, signal, ts) else track(b, signal, ts)
        return state
    }

    private fun enterNoBody() {
        phase = PushupPhase.NO_BODY
        hint = HINT_FRAME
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
        if (baseline == null) {
            phase = PushupPhase.CALIBRATING
            hint = HINT_STRAIGHTEN
        } else {
            phase = PushupPhase.UP
            hint = HINT_STRAIGHTEN
        }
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
                }
                updateDrift(b)
                if (isUp) {
                    // Voltou sem chegar embaixo: flexão rasa ou movimento rejeitado.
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
                    return
                }
                val elbowOk = b.angle.isNaN() || b.angle <= config.maxElbowDownDeg
                if (signal <= downLevel && elbowOk) {
                    val shoulderDescent = (b.sy - ref.sy) / ref.sw
                    val drop = ref.signal - signal
                    if (shoulderDescent >= config.minShoulderShare * drop) {
                        phase = PushupPhase.DOWN
                        hint = HINT_GO_UP
                    } else {
                        rejected = true
                        hint = HINT_STEADY
                    }
                }
            }
            PushupPhase.DOWN -> {
                updateDrift(b)
                if (!isUp) return
                val valid = maxDrift <= config.maxWristDrift && ts - repStartMs >= config.minRepMs
                if (valid) reps++
                phase = PushupPhase.UP
                clearRep()
                setTop(b, signal)
                if (reps >= target) {
                    done = true
                    hint = HINT_DONE
                } else {
                    hint = if (valid) HINT_GO_DOWN else HINT_SLOWER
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
    }

    private fun resetCalibration() {
        calCount = 0
        calSum = 0.0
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
        val lw = ok(f.leftWrist) ?: return null
        val rw = ok(f.rightWrist) ?: return null
        val sw = hypot(ls.x - rs.x, ls.y - rs.y)
        if (sw < 1e-3f) return null
        val angles = listOfNotNull(
            ok(f.leftElbow)?.let { elbowAngle(ls, it, lw) },
            ok(f.rightElbow)?.let { elbowAngle(rs, it, rw) },
        ).filter { !it.isNaN() }
        val angle = if (angles.isEmpty()) Float.NaN else angles.average().toFloat()
        return Body(
            wx = (lw.x + rw.x) / 2f,
            wy = (lw.y + rw.y) / 2f,
            sy = (ls.y + rs.y) / 2f,
            sw = sw,
            angle = angle,
        )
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
        const val HINT_STRAIGHTEN = "Fique com os braços esticados"
        const val HINT_GO_DOWN = "Desça até dobrar os cotovelos"
        const val HINT_GO_UP = "Agora suba"
        const val HINT_STEADY = "Deixe o celular parado no chão"
        const val HINT_SLOWER = "Mais devagar"
        const val HINT_DONE = "Pronto!"
    }
}
