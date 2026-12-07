package br.renan.renanwake.pose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

class PushupCounterTest {

    /**
     * Gera poses sintéticas a 30 fps. Geometria em pixels (imagem 480x640, y para baixo):
     * em cima, ombros em y=300 com largura 160 e pulsos fixos em y=560 (sinal base ≈ 1,625).
     * A profundidade d (0 = braços esticados, 1 = embaixo) desce os ombros, aproxima o corpo
     * da câmera (ombros mais largos) e fecha o cotovelo de 175° até 75°.
     * [tucked] = cotovelo junto do corpo: o braço aponta para a câmera e em 2D só fecha até 130°.
     * [side] = celular ao lado: ombros sobrepostos, braço de trás encoberto, braço de comprimento fixo.
     */
    private class Sim(
        val counter: PushupCounter,
        val elbows: Boolean = true,
        val noisePx: Float = 0f,
        seed: Int = 42,
        val tucked: Boolean = false,
        val side: Boolean = false,
    ) {
        var t = 0L
        /** O corpo encobre a mão esquerda (confiança baixa). */
        var hiddenHand = false
        val rnd = Random(seed)
        val states = mutableListOf<CounterState>()
        val last: CounterState get() = states.last()

        fun frame(
            d: Float,
            dx: Float = 0f,
            dy: Float = 0f,
            yScale: Float = 1f,
            noseDy: Float = 0f,
            visible: Boolean = true,
            elbowsOverride: Boolean = elbows,
        ) {
            val f = if (!visible) {
                PoseFrame(t, null, null, null, null, null, null, null)
            } else {
                pose(d, dx, dy, yScale, noseDy, elbowsOverride)
            }
            states += counter.onFrame(f)
            t += FRAME_MS
        }

        fun hold(ms: Long, d: Float = 0f) = repeat(frames(ms)) { frame(d) }

        fun gap(ms: Long) = repeat(frames(ms)) { frame(0f, visible = false) }

        /** Quadro-lixo visto em vídeo real: ombros colapsados num ponto (largura ≈ 2 px). */
        fun glitch() {
            val s = Point(CX, 300f, 0.9f)
            val s2 = Point(CX + 2f, 300f, 0.9f)
            val w = Point(CX, 560f, 0.9f)
            states += counter.onFrame(PoseFrame(t, s, s, s2, null, null, w, w))
            t += FRAME_MS
        }

        /** Move a profundidade de [from] até [to] em [ms]. */
        fun move(from: Float, to: Float, ms: Long = 400) {
            val n = frames(ms)
            for (i in 1..n) frame(from + (to - from) * ease(i.toFloat() / n))
        }

        /** Uma flexão: desce em downMs, segura embaixo, sobe em upMs, segura em cima. */
        fun rep(depth: Float = 1f, downMs: Long = 500, bottomMs: Long = 100, upMs: Long = 500, topMs: Long = 300) {
            val n = frames(downMs)
            for (i in 1..n) frame(depth * ease(i.toFloat() / n))
            hold(bottomMs, depth)
            val m = frames(upMs)
            for (i in 1..m) frame(depth * (1f - ease(i.toFloat() / m)))
            hold(topMs)
        }

        fun calibrate() = hold(2000)

        private fun pose(d: Float, dx: Float, dy: Float, ys: Float, noseDy: Float, withElbows: Boolean): PoseFrame {
            val sy = 300f + 182f * d
            val sw = if (side) 16f else 160f + 40f * d
            val wy = 560f
            val angle = when {
                side -> Math.toDegrees(2.0 * asin(((wy - sy) / SIDE_ARM_PX).toDouble())).toFloat().coerceAtMost(175f)
                tucked -> 175f - 45f * d
                else -> 175f - 100f * d
            }
            val ls = CX - sw / 2 to sy
            val rs = CX + sw / 2 to sy
            val lw = CX - (if (side) 8f else 110f) to wy
            val rw = CX + (if (side) 8f else 110f) to wy
            val le = elbow(ls, lw, angle, -1f)
            val re = elbow(rs, rw, angle, 1f)
            val nose = CX to sy - 70f + noseDy
            fun p(xy: Pair<Float, Float>, confidence: Float = 0.9f): Point {
                val x = xy.first + dx + noise()
                val y = CY + (xy.second - CY) * ys + dy + noise()
                return Point(x, y, confidence)
            }
            val leftArm = if (side || hiddenHand) 0.2f else 0.9f
            return PoseFrame(
                timestampMs = t,
                nose = p(nose),
                leftShoulder = p(ls),
                rightShoulder = p(rs),
                leftElbow = if (withElbows) p(le, leftArm) else null,
                rightElbow = if (withElbows) p(re) else null,
                leftWrist = p(lw, leftArm),
                rightWrist = p(rw),
            )
        }

        /** Cotovelo afastado para fora do segmento ombro-pulso de modo a formar o ângulo pedido. */
        private fun elbow(s: Pair<Float, Float>, w: Pair<Float, Float>, angleDeg: Float, side: Float): Pair<Float, Float> {
            val vx = w.first - s.first
            val vy = w.second - s.second
            val len = hypot(vx, vy)
            var nx = -vy / len
            var ny = vx / len
            if (nx * side < 0) { nx = -nx; ny = -ny }
            val h = (len / 2f) / tan(Math.toRadians(angleDeg / 2.0)).toFloat()
            return (s.first + vx / 2 + nx * h) to (s.second + vy / 2 + ny * h)
        }

        private fun noise(): Float = if (noisePx == 0f) 0f else (gaussian() * noisePx)

        private fun gaussian(): Float {
            val u1 = rnd.nextDouble().coerceAtLeast(1e-9)
            val u2 = rnd.nextDouble()
            return (sqrt(-2 * ln(u1)) * cos(2 * PI * u2)).toFloat()
        }
    }

    @Test
    fun dezFlexoesValidasContamDezEConcluem() {
        val sim = Sim(PushupCounter(10), noisePx = 2f)
        sim.calibrate()
        assertEquals(PushupPhase.UP, sim.last.phase)
        repeat(10) { i ->
            sim.rep()
            assertEquals(i + 1, sim.last.reps)
        }
        assertTrue(sim.last.done)
        assertTrue(sim.states.any { it.phase == PushupPhase.DOWN })
        // Depois de concluir, nada mais muda.
        repeat(3) { sim.rep() }
        assertEquals(10, sim.last.reps)
    }

    @Test
    fun flexoesValidasSemCotovelosVisiveisContam() {
        val sim = Sim(PushupCounter(5), elbows = false)
        sim.calibrate()
        repeat(5) { sim.rep() }
        assertEquals(5, sim.last.reps)
        assertTrue(sim.last.done)
    }

    @Test
    fun calibracaoExigeUmSegundoEMeioParado() {
        val sim = Sim(PushupCounter(10))
        sim.hold(1400)
        assertEquals(PushupPhase.CALIBRATING, sim.last.phase)
        assertEquals("Fique com os braços esticados", sim.last.hint)
        sim.hold(200)
        assertEquals(PushupPhase.UP, sim.last.phase)
    }

    @Test
    fun flexoesRasasNaoContam() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        repeat(10) { sim.rep(depth = 0.35f) }
        assertEquals(0, sim.last.reps)
        assertFalse(sim.states.any { it.phase == PushupPhase.DOWN })
    }

    @Test
    fun ruidoNaoConta() {
        val sim = Sim(PushupCounter(10), noisePx = 8f)
        sim.calibrate()
        sim.hold(10_000)
        assertEquals(0, sim.last.reps)
    }

    @Test
    fun tremorDosOmbrosNaoConta() {
        val sim = Sim(PushupCounter(10), noisePx = 2f)
        sim.calibrate()
        // Tremor de 8 Hz com amplitude grande: ombros oscilam até metade da profundidade.
        val n = (6000 / FRAME_MS).toInt()
        for (i in 0 until n) {
            val d = 0.5f * (0.5f - 0.5f * cos(2 * PI * 8.0 * i * FRAME_MS / 1000.0).toFloat())
            sim.frame(d)
        }
        assertEquals(0, sim.last.reps)
    }

    @Test
    fun mexerSoACabecaNaoConta() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        val n = (8000 / FRAME_MS).toInt()
        for (i in 0 until n) {
            val noseDy = 200f * sin(2 * PI * 0.8 * i * FRAME_MS / 1000.0).toFloat()
            sim.frame(0f, noseDy = noseDy)
        }
        assertEquals(0, sim.last.reps)
    }

    @Test
    fun celularChacoalhandoComTranslacaoGlobalNaoConta() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        val rnd = Random(7)
        repeat((8000 / FRAME_MS).toInt()) {
            sim.frame(0f, dx = rnd.nextFloat() * 160f - 80f, dy = rnd.nextFloat() * 240f - 120f)
        }
        // Balanço lento e amplo: tudo sobe e desce junto.
        val n = (8000 / FRAME_MS).toInt()
        for (i in 0 until n) {
            sim.frame(0f, dy = 200f * sin(2 * PI * 1.0 * i * FRAME_MS / 1000.0).toFloat())
        }
        assertEquals(0, sim.last.reps)
    }

    @Test
    fun celularInclinandoSemCotovelosNaoConta() {
        // Inclinação do celular achata a imagem na vertical: o sinal cai como numa flexão,
        // mas os pulsos se movem e os ombros quase não descem.
        val sim = Sim(PushupCounter(10), elbows = false)
        sim.calibrate()
        val n = (10_000 / FRAME_MS).toInt()
        for (i in 0 until n) {
            val s = 1f - 0.6f * (0.5f - 0.5f * cos(2 * PI * 0.7 * i * FRAME_MS / 1000.0).toFloat())
            sim.frame(0f, yScale = s)
        }
        assertEquals(0, sim.last.reps)
        assertFalse(sim.states.any { it.phase == PushupPhase.DOWN })
    }

    @Test
    fun corpoSomeNoMeioPausaEContinua() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        repeat(4) { sim.rep() }
        assertEquals(4, sim.last.reps)
        sim.gap(1000)
        assertEquals(PushupPhase.NO_BODY, sim.last.phase)
        assertEquals("Enquadre ombros e mãos", sim.last.hint)
        assertEquals(4, sim.last.reps)
        sim.hold(500)
        assertEquals(PushupPhase.UP, sim.last.phase)
        repeat(6) { sim.rep() }
        assertEquals(10, sim.last.reps)
        assertTrue(sim.last.done)
    }

    @Test
    fun corpoSomeNaDescidaNaoContaARepeticaoIncompleta() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        sim.rep()
        // Desce, some por 1 s, volta embaixo e sobe: essa não conta.
        repeat(15) { sim.frame(it / 15f) }
        sim.gap(1000)
        sim.hold(200, 1f)
        repeat(15) { sim.frame(1f - (it + 1) / 15f) }
        sim.hold(300)
        assertEquals(1, sim.last.reps)
        sim.rep()
        assertEquals(2, sim.last.reps)
    }

    @Test
    fun falhaDeUmQuadroNaoInterrompe() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        repeat(3) {
            repeat(10) { i -> sim.frame(i / 10f) }
            sim.frame(1f, visible = false)
            sim.frame(1f, visible = false)
            sim.hold(100, 1f)
            repeat(15) { i -> sim.frame(1f - (i + 1) / 15f) }
            sim.hold(300)
        }
        assertEquals(3, sim.last.reps)
        assertFalse(sim.states.any { it.phase == PushupPhase.NO_BODY })
    }

    @Test
    fun repeticoesRapidasDemaisNaoContam() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        // Ciclos completos de 270 ms: a parte abaixo de 85% nunca chega a 300 ms.
        repeat(20) { sim.rep(downMs = 100, bottomMs = 0, upMs = 100, topMs = 70) }
        assertEquals(0, sim.last.reps)
        // Depois, flexões normais voltam a contar.
        sim.hold(300)
        sim.rep()
        assertEquals(1, sim.last.reps)
    }

    @Test
    fun baixaConfiancaViraSemCorpo() {
        val counter = PushupCounter(10)
        val p = Point(100f, 100f, 0.4f)
        val s = counter.onFrame(PoseFrame(0, p, p, p, p, p, p, p))
        assertEquals(PushupPhase.NO_BODY, s.phase)
        assertEquals(0, s.reps)
    }

    // Os três testes abaixo reproduzem o que apareceu em vídeos reais do YouTube (MediaPipe BlazePose).

    @Test
    fun meiasFlexoesSemEsticarOsBracosNaoContam() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        sim.move(0f, 1f)
        repeat(6) {
            sim.move(1f, 0.45f, 300) // cotovelo ≈ 130°: não estica
            sim.move(0.45f, 1f, 300)
        }
        assertEquals(0, sim.last.reps)
        sim.move(1f, 0f, 500)
        sim.hold(300)
        assertEquals(1, sim.last.reps)
    }

    @Test
    fun paradaComCotoveloQuaseEsticadoConta() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        sim.move(0f, 1f, 500)
        sim.move(1f, 0.3f, 500) // cotovelo ≈ 145°, sinal ≈ 73% da base
        sim.hold(800, 0.3f)
        assertEquals(1, sim.last.reps)
    }

    @Test
    fun quadroComOmbrosColapsadosNaoQuebraAProximaFlexao() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        sim.rep()
        sim.glitch() // no meio do rastreio: descartado pelo salto na largura dos ombros
        sim.hold(300)
        sim.gap(400) // perde o corpo e volta com lixo, como aos 8 s do vídeo
        sim.glitch()
        sim.hold(300)
        sim.rep()
        sim.rep()
        assertEquals(3, sim.last.reps)
    }

    // Feedback para a tela: por que contou ou não, profundidade e o que está sendo visto.

    @Test
    fun eventosDizemPorQueContouOuNao() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        assertEquals(1f, sim.last.calibration)
        assertEquals(null, sim.last.event)

        sim.rep()
        assertEquals(RepEvent.COUNTED, sim.last.event)
        val seq = sim.last.eventSeq

        sim.rep(depth = 0.5f)
        assertEquals(RepEvent.SHALLOW, sim.last.event)
        assertEquals(seq + 1, sim.last.eventSeq)

        sim.rep(downMs = 100, bottomMs = 0, upMs = 100)
        assertEquals(RepEvent.TOO_FAST, sim.last.event)

        sim.move(0f, 1f)
        sim.gap(1000)
        assertEquals(RepEvent.BODY_LOST, sim.last.event)
        assertEquals(1, sim.last.reps)
    }

    @Test
    fun profundidadeVaiDeZeroAUm() {
        val sim = Sim(PushupCounter(10))
        sim.calibrate()
        assertTrue(sim.last.depth < 0.05f)
        sim.move(0f, 1f)
        assertEquals(1f, sim.last.depth)
        assertTrue(sim.last.elbowDeg!! < 90f)
        sim.move(1f, 0f)
        sim.hold(300)
        assertTrue(sim.last.depth < 0.05f)
    }

    @Test
    fun cotoveloJuntoDoCorpoConta() {
        val sim = Sim(PushupCounter(5), tucked = true)
        sim.calibrate()
        repeat(5) { sim.rep() }
        assertEquals(5, sim.last.reps)
        assertTrue(sim.last.done)
    }

    @Test
    fun meiaFlexaoComCotoveloJuntoDoCorpoNaoConta() {
        val sim = Sim(PushupCounter(5), tucked = true)
        sim.calibrate()
        repeat(4) { sim.rep(depth = 0.6f) }
        assertEquals(0, sim.last.reps)
        assertEquals(RepEvent.SHALLOW, sim.last.event)
    }

    @Test
    fun rigorFacilContaDescidaMaisRasaQueONormalRecusa() {
        val normal = Sim(PushupCounter(5, Rigor.NORMAL.counterConfig()))
        normal.calibrate()
        repeat(3) { normal.rep(depth = EASY_DEPTH) }
        assertEquals(0, normal.last.reps)

        val easy = Sim(PushupCounter(5, Rigor.EASY.counterConfig()))
        easy.calibrate()
        repeat(3) { easy.rep(depth = EASY_DEPTH) }
        assertEquals(3, easy.last.reps)
    }

    @Test
    fun rigorRigidoRecusaDescidaQueONormalConta() {
        val normal = Sim(PushupCounter(5))
        normal.calibrate()
        repeat(3) { normal.rep(depth = STRICT_DEPTH) }
        assertEquals(3, normal.last.reps)

        val strict = Sim(PushupCounter(5, Rigor.STRICT.counterConfig()))
        strict.calibrate()
        repeat(3) { strict.rep(depth = STRICT_DEPTH) }
        assertEquals(0, strict.last.reps)
    }

    @Test
    fun flexaoDeLadoConta() {
        val sim = Sim(PushupCounter(5), side = true)
        sim.calibrate()
        assertEquals(PushupPhase.UP, sim.last.phase)
        repeat(3) { sim.rep() }
        repeat(2) { sim.rep(depth = 0.5f) }
        assertEquals(3, sim.last.reps)
    }

    @Test
    fun maoEncobertaNoFundoAindaConta() {
        val sim = Sim(PushupCounter(5))
        sim.calibrate()
        sim.move(0f, 1f)
        sim.hiddenHand = true
        sim.hold(600, 1f)
        sim.hiddenHand = false
        sim.move(1f, 0f)
        sim.hold(300)
        assertEquals(1, sim.last.reps)
        assertEquals(RepEvent.COUNTED, sim.last.event)
    }

    @Test
    fun informaOQueEstaVendo() {
        val sim = Sim(PushupCounter(10), elbows = false)
        sim.hold(300)
        assertEquals(BodySeen(shoulders = true, elbows = false, wrists = true), sim.last.seen)
        sim.gap(600)
        assertEquals(BodySeen.NONE, sim.last.seen)

        val counter = PushupCounter(10)
        val good = Point(100f, 100f, 0.9f)
        val bad = Point(100f, 300f, 0.2f)
        val s = counter.onFrame(PoseFrame(0, good, good, Point(200f, 100f, 0.9f), null, null, bad, bad))
        assertEquals(PushupPhase.NO_BODY, s.phase)
        assertEquals(PushupCounter.HINT_NO_HANDS, s.hint)
    }

    private companion object {
        const val FRAME_MS = 33L
        /** Descida que só o rigor Fácil aceita (cotovelo em ~115°). */
        const val EASY_DEPTH = 0.6f
        /** Descida que o Normal aceita e o Rígido recusa (cotovelo em ~105°). */
        const val STRICT_DEPTH = 0.7f
        const val CX = 240f
        const val CY = 320f
        const val SIDE_ARM_PX = 262f
        fun frames(ms: Long) = ((ms + FRAME_MS - 1) / FRAME_MS).toInt()
        fun ease(x: Float) = (0.5f - 0.5f * cos(PI * x).toFloat())
    }
}
