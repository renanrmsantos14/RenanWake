package br.renan.renanwake.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreaksTest {
    // 07/12/2026 é segunda-feira.
    private val monday = LocalDate.of(2026, 12, 7)
    private fun days(vararg offsets: Long) = offsets.map { monday.plusDays(it) }.toSet()

    @Test
    fun semHistoricoASequenciaEZero() {
        assertEquals(0, Streaks.current(emptySet(), monday))
    }

    @Test
    fun contaDiasSeguidosAteHoje() {
        assertEquals(3, Streaks.current(days(0, -1, -2), monday))
    }

    @Test
    fun hojeSemFlexoesAindaMantemASequenciaDeOntem() {
        assertEquals(2, Streaks.current(days(-1, -2), monday))
    }

    @Test
    fun umDiaEmBrancoZeraASequencia() {
        assertEquals(0, Streaks.current(days(-2, -3), monday))
        assertEquals(1, Streaks.current(days(0, -2, -3), monday))
    }

    @Test
    fun doisAlarmesNoMesmoDiaContamUmDia() {
        val wakes = listOf(Wake(monday, "06:00", 10), Wake(monday, "07:00", 10))
        assertEquals(1, Streaks.current(wakes.map { it.date }.toSet(), monday))
    }

    @Test
    fun semanaVaiDeSegundaADomingoEMarcaHoje() {
        val wednesday = monday.plusDays(2)
        val week = Streaks.week(days(0, 2), wednesday)
        assertEquals(listOf("S", "T", "Q", "Q", "S", "S", "D"), week.map { it.label })
        assertEquals(listOf(true, false, true, false, false, false, false), week.map { it.done })
        assertEquals(2, week.indexOfFirst { it.today })
        assertEquals(1, week.count { it.today })
    }

    @Test
    fun uiJuntaSequenciaSemanaEHoje() {
        val ui = Streaks.ui(days(0, -1), monday)
        assertEquals(2, ui.days)
        assertTrue(ui.doneToday)
        assertFalse(Streaks.ui(days(-1), monday).doneToday)
    }
}
