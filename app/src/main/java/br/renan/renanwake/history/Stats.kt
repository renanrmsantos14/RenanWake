package br.renan.renanwake.history

import java.time.DayOfWeek
import java.time.LocalDate

/** Total de flexões de um dia. */
data class DayTotal(val date: LocalDate, val pushups: Int)

/** Números da tela de estatísticas. */
data class StatsUi(
    val today: Int,
    val week: Int,
    val month: Int,
    val total: Int,
    val bestDay: DayTotal?,
    val bestSet: Int,
    val bestStreak: Int,
)

/** Contas puras sobre o histórico de flexões. */
object Stats {
    fun summary(wakes: List<Wake>, today: LocalDate): StatsUi {
        val monday = today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        val sunday = monday.plusDays(6)
        val perDay = wakes.groupBy { it.date }.mapValues { (_, list) -> list.sumOf { it.pushups } }
        val bestDay = perDay.filterValues { it > 0 }
            .map { (date, n) -> DayTotal(date, n) }
            .maxWithOrNull(compareBy<DayTotal> { it.pushups }.thenBy { it.date })
        return StatsUi(
            today = perDay[today] ?: 0,
            week = wakes.filter { it.date in monday..sunday }.sumOf { it.pushups },
            month = wakes.filter { it.date.year == today.year && it.date.month == today.month }.sumOf { it.pushups },
            total = wakes.sumOf { it.pushups },
            bestDay = bestDay,
            bestSet = wakes.maxOfOrNull { it.pushups } ?: 0,
            bestStreak = Streaks.best(wakes),
        )
    }

    /** Exatamente [n] dias em ordem crescente, terminando em [today]; 0 nos dias vazios. */
    fun lastDays(wakes: List<Wake>, today: LocalDate, n: Int): List<DayTotal> {
        val perDay = wakes.groupBy { it.date }.mapValues { (_, list) -> list.sumOf { it.pushups } }
        return (n - 1 downTo 0).map { back ->
            val date = today.minusDays(back.toLong())
            DayTotal(date, perDay[date] ?: 0)
        }
    }

    /** Dias do mais recente para o mais antigo; dentro do dia, o último registro primeiro. */
    fun byDay(wakes: List<Wake>): List<Pair<LocalDate, List<Wake>>> =
        wakes.groupBy { it.date }
            .toSortedMap(compareByDescending<LocalDate> { it })
            .map { (date, list) -> date to list.asReversed() }

    /** Registros de hoje, do mais recente para o mais antigo. */
    fun todayWakes(wakes: List<Wake>, today: LocalDate): List<Wake> =
        wakes.filter { it.date == today }.asReversed()
}
