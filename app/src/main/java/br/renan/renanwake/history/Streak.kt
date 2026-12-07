package br.renan.renanwake.history

import java.time.DayOfWeek
import java.time.LocalDate

/** Um alarme desligado com flexões. */
data class Wake(val date: LocalDate, val time: String, val pushups: Int)

/** Um dia da semana atual na fileira da sequência. */
data class DayMark(val label: String, val done: Boolean, val today: Boolean)

/** O que as telas mostram sobre a sequência de dias. */
data class StreakUi(val days: Int, val doneToday: Boolean, val week: List<DayMark>)

/** Regras puras da sequência: dias seguidos em que pelo menos um alarme foi desligado com flexões. */
object Streaks {
    private val labels = listOf("S", "T", "Q", "Q", "S", "S", "D")

    /**
     * Dias seguidos até hoje. Se hoje ainda não tem flexões, a sequência de ontem continua valendo
     * (só zera quando um dia inteiro passa em branco).
     */
    fun current(days: Set<LocalDate>, today: LocalDate): Int {
        var day = if (today in days) today else today.minusDays(1)
        var count = 0
        while (day in days) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    /** Segunda a domingo da semana de [today]. */
    fun week(days: Set<LocalDate>, today: LocalDate): List<DayMark> {
        val monday = today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        return (0..6).map { i ->
            val date = monday.plusDays(i.toLong())
            DayMark(label = labels[i], done = date in days, today = date == today)
        }
    }

    fun ui(days: Set<LocalDate>, today: LocalDate) =
        StreakUi(days = current(days, today), doneToday = today in days, week = week(days, today))
}
