package br.renan.renanwake.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StatsTest {
    // 09/12/2026 é quarta-feira; a semana vai de 07/12 a 13/12.
    private val today = LocalDate.of(2026, 12, 9)
    private fun wake(date: LocalDate, pushups: Int, time: String = "06:00") = Wake(date, time, pushups, Source.TRAINING)

    @Test
    fun historicoVazioZeraTudo() {
        val s = Stats.summary(emptyList(), today)
        assertEquals(StatsUi(0, 0, 0, 0, null, 0, 0), s)
        assertEquals(emptyList<Pair<LocalDate, List<Wake>>>(), Stats.byDay(emptyList()))
        assertEquals(emptyList<Wake>(), Stats.todayWakes(emptyList(), today))
    }

    @Test
    fun totaisDeDiaSemanaMesEGeral() {
        val wakes = listOf(
            wake(LocalDate.of(2026, 11, 30), 40), // mês anterior
            wake(LocalDate.of(2026, 12, 6), 5), // domingo da semana anterior
            wake(LocalDate.of(2026, 12, 7), 10), // segunda
            wake(today, 15),
            wake(today, 20, "18:00"),
            wake(LocalDate.of(2026, 12, 13), 7), // domingo, ainda na semana
            wake(LocalDate.of(2026, 12, 14), 100), // semana seguinte
        )
        val s = Stats.summary(wakes, today)
        assertEquals(35, s.today)
        assertEquals(10 + 35 + 7, s.week)
        assertEquals(5 + 10 + 35 + 7 + 100, s.month)
        assertEquals(40 + 5 + 10 + 35 + 7 + 100, s.total)
    }

    @Test
    fun melhorDiaMaiorSerieEMelhorSequencia() {
        val wakes = listOf(
            wake(today.minusDays(2), 30),
            wake(today.minusDays(1), 20),
            wake(today.minusDays(1), 10),
            wake(today, 25),
        )
        val s = Stats.summary(wakes, today)
        assertEquals(DayTotal(today.minusDays(2), 30), s.bestDay)
        assertEquals(30, s.bestSet)
        assertEquals(3, s.bestStreak)
    }

    @Test
    fun empateDeMelhorDiaFicaComOMaisRecente() {
        val wakes = listOf(wake(today.minusDays(3), 20), wake(today.minusDays(1), 20))
        assertEquals(today.minusDays(1), Stats.summary(wakes, today).bestDay!!.date)
    }

    @Test
    fun soEmergenciaNaoTemMelhorDia() {
        assertNull(Stats.summary(listOf(Wake(today, "06:00", 0)), today).bestDay)
    }

    @Test
    fun ultimosDiasTemNItensComZeroNosVazios() {
        val wakes = listOf(wake(today, 12), wake(today.minusDays(2), 8))
        val days = Stats.lastDays(wakes, today, 4)
        assertEquals(4, days.size)
        assertEquals(listOf(today.minusDays(3), today.minusDays(2), today.minusDays(1), today), days.map { it.date })
        assertEquals(listOf(0, 8, 0, 12), days.map { it.pushups })
    }

    @Test
    fun porDiaVemDoMaisRecenteComRegistrosEmOrdemInversa() {
        val a = wake(today.minusDays(1), 10, "06:00")
        val b = wake(today, 5, "07:00")
        val c = Wake(today, "08:00", 0)
        val grouped = Stats.byDay(listOf(a, b, c))
        assertEquals(listOf(today, today.minusDays(1)), grouped.map { it.first })
        assertEquals(listOf(c, b), grouped[0].second)
        assertEquals(listOf(a), grouped[1].second)
        assertEquals(listOf(c, b), Stats.todayWakes(listOf(a, b, c), today))
    }
}
