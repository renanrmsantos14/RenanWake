package br.renan.renanwake.ring

import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PushupPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CueTest {
    private fun state(phase: PushupPhase, depth: Float = 0f, reps: Int = 0) =
        CounterState(reps = reps, target = 10, phase = phase, done = false, hint = null, depth = depth)

    @Test
    fun primeiroEstadoNaoBipa() {
        assertNull(cue(null, state(PushupPhase.UP)))
    }

    @Test
    fun corpoIdentificadoDepoisDeCalibrarBipaPronto() {
        assertEquals(Cue.READY, cue(state(PushupPhase.CALIBRATING), state(PushupPhase.UP)))
    }

    @Test
    fun corpoReencontradoBipaPronto() {
        assertEquals(Cue.READY, cue(state(PushupPhase.NO_BODY), state(PushupPhase.UP)))
    }

    @Test
    fun descidaRasaNaoBipa() {
        assertNull(cue(state(PushupPhase.UP), state(PushupPhase.DOWN, depth = 0.6f)))
    }

    @Test
    fun chegarNoFundoBipaUmaVezSo() {
        val shallow = state(PushupPhase.DOWN, depth = 0.6f)
        val deep = state(PushupPhase.DOWN, depth = 1f)
        assertEquals(Cue.DOWN_OK, cue(shallow, deep))
        assertNull(cue(deep, state(PushupPhase.DOWN, depth = 1.2f)))
    }

    @Test
    fun flexaoContadaBipaContouENaoPronto() {
        val deep = state(PushupPhase.DOWN, depth = 1f)
        assertEquals(Cue.COUNTED, cue(deep, state(PushupPhase.UP, reps = 1)))
    }

    @Test
    fun subirSemContarNaoBipa() {
        assertNull(cue(state(PushupPhase.DOWN, depth = 0.6f), state(PushupPhase.UP)))
        assertNull(cue(state(PushupPhase.UP), state(PushupPhase.UP)))
    }
}
