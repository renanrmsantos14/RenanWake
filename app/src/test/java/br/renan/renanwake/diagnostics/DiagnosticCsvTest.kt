package br.renan.renanwake.diagnostics

import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.Point
import br.renan.renanwake.pose.PoseFrame
import br.renan.renanwake.pose.PushupPhase
import br.renan.renanwake.pose.RepEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticCsvTest {
    private val state = CounterState(
        reps = 3, target = 10, phase = PushupPhase.DOWN, done = false, hint = null,
        depth = 0.756f, event = RepEvent.COUNTED, eventSeq = 3,
    )
    private val shoulder = Point(331.34f, 55.7f, 0.9994f)
    private val frame = PoseFrame(1234, null, shoulder, shoulder, null, null, shoulder, null)

    @Test
    fun linhaTemTempoSetePontosEOResultadoDoContador() {
        val line = DiagnosticCsv.line(frame, state, newEvent = true)
        val p = "331.3,55.7,0.999"
        assertEquals("1234,,,,$p,$p,,,,,,,$p,,,,DOWN,3,0.76,COUNTED\n", line)
        assertEquals(26, line.trim().split(",").size)
    }

    @Test
    fun eventoSoApareceNoQuadroEmQueAconteceu() {
        assertTrue(DiagnosticCsv.line(frame, state, newEvent = false).endsWith(",0.76,\n"))
    }

    @Test
    fun cabecalhoComecaComCerquilha() {
        val header = DiagnosticCsv.header("0.0.40", "EASY", 10, "2026-12-08T06:30")
        assertTrue(header.lines().filter { it.isNotEmpty() }.all { it.startsWith("#") })
        assertTrue(header.contains("rigor=EASY target=10"))
    }
}
