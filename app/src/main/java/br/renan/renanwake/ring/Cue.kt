package br.renan.renanwake.ring

import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PushupPhase

/** Bipe de cada etapa da flexão: corpo identificado, descida suficiente e flexão contada. */
enum class Cue { READY, DOWN_OK, COUNTED }

/**
 * Bipe que a passagem de [previous] para [state] pede, ou null. Função pura.
 * Sem estado anterior (tela aberta ou recriada) não bipa: nada mudou ainda.
 */
fun cue(previous: CounterState?, state: CounterState): Cue? {
    if (previous == null) return null
    if (state.reps > previous.reps) return Cue.COUNTED
    val before = command(previous).tone
    val now = command(state).tone
    return when {
        now == CommandTone.UP && before != CommandTone.UP -> Cue.DOWN_OK
        state.phase == PushupPhase.UP && before == CommandTone.WAIT -> Cue.READY
        else -> null
    }
}
