package br.renan.renanwake.alarm

import java.time.LocalTime
import java.time.ZonedDateTime

const val DEFAULT_PUSHUPS = 10

/**
 * [days] usa [DayOfWeek.getValue] (1 = segunda ... 7 = domingo). Vazio = toca uma vez só.
 * [soundUri] nulo = som de alarme padrão do sistema.
 */
data class Alarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val days: Set<Int> = emptySet(),
    val enabled: Boolean = true,
    val soundUri: String? = null,
    val pushups: Int = DEFAULT_PUSHUPS,
)

private val dayLabels = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

fun dayLabel(dayOfWeek: Int): String = dayLabels[dayOfWeek - 1]

fun Alarm.timeText(): String = "%02d:%02d".format(hour, minute)

fun Alarm.daysText(): String = when {
    days.isEmpty() -> "Uma vez"
    days.size == 7 -> "Todos os dias"
    else -> days.sorted().joinToString(", ") { dayLabel(it) }
}

/**
 * Próximo disparo estritamente depois de [now], ou nulo se o alarme está desligado.
 * Sem dias marcados: hoje, se a hora ainda não passou, senão amanhã.
 */
fun nextTrigger(alarm: Alarm, now: ZonedDateTime): ZonedDateTime? {
    if (!alarm.enabled) return null
    val today = now.toLocalDate()
    for (offset in 0L..7L) {
        val date = today.plusDays(offset)
        val allowed = alarm.days.isEmpty() || date.dayOfWeek.value in alarm.days
        if (!allowed) continue
        val candidate = ZonedDateTime.of(date, LocalTime.of(alarm.hour, alarm.minute), now.zone)
        if (candidate.isAfter(now)) return candidate
    }
    return null
}
