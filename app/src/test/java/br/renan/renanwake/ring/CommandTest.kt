package br.renan.renanwake.ring

import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PushupPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandTest {
    private fun state(phase: PushupPhase, depth: Float = 0f) =
        CounterState(reps = 0, target = 10, phase = phase, done = false, hint = null, depth = depth)

    @Test
    fun calibrandoManda_esperar() {
        val c = command(state(PushupPhase.CALIBRATING))
        assertEquals("ESPERE", c.title)
        assertEquals("Fique parado com os braços esticados", c.detail)
        assertEquals(CommandTone.WAIT, c.tone)
    }

    @Test
    fun emCimaManda_descer() {
        val c = command(state(PushupPhase.UP))
        assertEquals("DESÇA", c.title)
        assertNull(c.detail)
        assertEquals(CommandTone.DOWN, c.tone)
    }

    @Test
    fun embaixoNoFundoManda_subir() {
        val c = command(state(PushupPhase.DOWN, depth = 1f))
        assertEquals("SUBA AGORA", c.title)
        assertEquals(CommandTone.UP, c.tone)
        assertEquals("Suba", c.spoken)
    }

    @Test
    fun embaixoSemChegarNoFundoManda_descerMais() {
        val c = command(state(PushupPhase.DOWN, depth = 0.6f))
        assertEquals("DESÇA MAIS", c.title)
        assertEquals(CommandTone.DOWN, c.tone)
        assertEquals("Desça", c.spoken)
    }

    @Test
    fun semCorpoManda_esperarEEnquadrar() {
        val c = command(state(PushupPhase.NO_BODY))
        assertEquals("ESPERE", c.title)
        assertEquals("Não vejo você: enquadre ombros e mãos", c.detail)
        assertEquals(CommandTone.WAIT, c.tone)
    }
}
