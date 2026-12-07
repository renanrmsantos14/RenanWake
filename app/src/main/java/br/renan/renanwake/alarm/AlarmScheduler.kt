package br.renan.renanwake.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import br.renan.renanwake.MainActivity
import java.time.ZonedDateTime

/** Agenda e cancela alarmes com `setAlarmClock` (exato, aparece no ícone de alarme do sistema). */
object AlarmScheduler {
    const val EXTRA_ALARM_ID = "alarmId"

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun firePendingIntent(context: Context, alarmId: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            alarmId,
            Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_ALARM_ID, alarmId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun showPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Agenda o próximo disparo, ou cancela se o alarme está desligado. Devolve o instante agendado. */
    fun schedule(context: Context, alarm: Alarm, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        val next = nextTrigger(alarm, now)
        if (next == null) {
            cancel(context, alarm.id)
            return null
        }
        val info = AlarmManager.AlarmClockInfo(next.toInstant().toEpochMilli(), showPendingIntent(context))
        alarmManager(context).setAlarmClock(info, firePendingIntent(context, alarm.id))
        return next
    }

    fun cancel(context: Context, alarmId: Int) {
        alarmManager(context).cancel(firePendingIntent(context, alarmId))
    }

    fun rescheduleAll(context: Context, alarms: List<Alarm>) {
        alarms.forEach { schedule(context, it) }
    }
}
