package br.renan.renanwake.ring

import android.os.SystemClock

/** Estado do alarme tocando, compartilhado entre o serviço e a tela (mesmo processo). */
object RingState {
    @Volatile var active = false
    @Volatile var alarmId = -1
    @Volatile var pushups = 10
    /** [SystemClock.elapsedRealtime] do início do toque. */
    @Volatile var startedAt = 0L
    /** A RingActivity está na tela agora. */
    @Volatile var visible = false

    fun begin(alarmId: Int, pushups: Int) {
        this.alarmId = alarmId
        this.pushups = pushups
        startedAt = SystemClock.elapsedRealtime()
        active = true
    }

    fun reset() {
        active = false
        visible = false
        alarmId = -1
        startedAt = 0L
    }

    fun elapsedMs(): Long =
        if (startedAt == 0L) 0L else SystemClock.elapsedRealtime() - startedAt
}
