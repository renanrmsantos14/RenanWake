package br.renan.renanwake.history

import java.time.DayOfWeek
import java.time.LocalDate

/** De onde veio um registro: alarme, treino livre ou lançamento manual. */
enum class Source(val code: String) {
    ALARM("a"),
    TRAINING("t"),
    MANUAL("m");

    companion object {
        /** Código desconhecido ou ausente vale como [ALARM] (registros antigos). */
        fun fromCode(code: String?): Source = entries.firstOrNull { it.code == code } ?: ALARM
    }
}

/** Um registro de flexões: alarme desligado, treino ou lançamento manual; Emergência quando [pushups] é 0. */
data class Wake(val date: LocalDate, val time: String, val pushups: Int, val source: Source = Source.ALARM) {
    val emergency: Boolean get() = pushups == 0
}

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

    /** Dias que valem para a sequência: cada Emergência apaga tudo o que veio antes dela. */
    fun days(wakes: List<Wake>): Set<LocalDate> =
        wakes.drop(wakes.indexOfLast { it.emergency } + 1).map { it.date }.toSet()

    /**
     * Maior sequência de dias seguidos já alcançada. Uma Emergência quebra a sequência em curso
     * naquele ponto; registros depois dela começam nova contagem.
     */
    fun best(wakes: List<Wake>): Int {
        var best = 0
        var segment = mutableSetOf<LocalDate>()
        for (w in wakes) {
            if (w.emergency) {
                best = maxOf(best, longestRun(segment))
                segment = mutableSetOf()
            } else {
                segment.add(w.date)
            }
        }
        return maxOf(best, longestRun(segment))
    }

    private fun longestRun(days: Set<LocalDate>): Int {
        var best = 0
        for (d in days) {
            if (d.minusDays(1) in days) continue
            var n = 1
            while (d.plusDays(n.toLong()) in days) n++
            best = maxOf(best, n)
        }
        return best
    }

    /** Segunda a domingo da semana de [today]. */
    fun week(days: Set<LocalDate>, today: LocalDate): List<DayMark> {
        val monday = today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        return (0..6).map { i ->
            val date = monday.plusDays(i.toLong())
            DayMark(label = labels[i], done = date in days, today = date == today)
        }
    }

    fun ui(wakes: List<Wake>, today: LocalDate) = ui(days(wakes), today)

    fun ui(days: Set<LocalDate>, today: LocalDate) =
        StreakUi(days = current(days, today), doneToday = today in days, week = week(days, today))
}
