package br.renan.renanwake.ring

import android.os.SystemClock
import br.renan.renanwake.alarm.DEFAULT_PUSHUPS

/** Estado do alarme tocando, compartilhado entre o serviço e a tela (mesmo processo). */
object RingState {
    @Volatile var active = false
    @Volatile var alarmId = -1
    @Volatile var pushups = DEFAULT_PUSHUPS
    /** [SystemClock.elapsedRealtime] do início do toque. */
    @Volatile var startedAt = 0L
    /** Instância da RingActivity que está na tela agora (nula = nenhuma). */
    @Volatile private var visibleOwner: Any? = null
    val visible: Boolean get() = visibleOwner != null

    fun shown(owner: Any) {
        visibleOwner = owner
    }

    /** Só a instância que está na tela pode se dar por escondida (uma antiga fechando não conta). */
    fun hidden(owner: Any) {
        if (visibleOwner === owner) visibleOwner = null
    }

    fun begin(alarmId: Int, pushups: Int) {
        this.alarmId = alarmId
        this.pushups = pushups
        startedAt = SystemClock.elapsedRealtime()
        active = true
    }

    fun reset() {
        active = false
        visibleOwner = null
        alarmId = -1
        startedAt = 0L
    }

    fun elapsedMs(): Long =
        if (startedAt == 0L) 0L else SystemClock.elapsedRealtime() - startedAt
}
