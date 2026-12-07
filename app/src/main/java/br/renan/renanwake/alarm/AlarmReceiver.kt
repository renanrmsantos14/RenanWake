package br.renan.renanwake.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.renan.renanwake.ring.AlarmService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/** Chamado pelo AlarmManager na hora do alarme. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        if (id < 0) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // Sobe o serviço primeiro: o som não pode esperar o reagendamento.
                AlarmStore(app).all().firstOrNull { it.id == id }?.let { AlarmService.start(app, it) }
                afterFired(app, id)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** Alarme repetido reagenda o próximo dia marcado; alarme único fica desligado. */
        suspend fun afterFired(context: Context, id: Int) {
            val store = AlarmStore(context)
            val alarm = store.all().firstOrNull { it.id == id } ?: return
            if (alarm.days.isEmpty()) {
                store.update { list -> list.map { if (it.id == id) it.copy(enabled = false) else it } }
            } else {
                AlarmScheduler.schedule(context, alarm, ZonedDateTime.now())
            }
        }
    }
}
