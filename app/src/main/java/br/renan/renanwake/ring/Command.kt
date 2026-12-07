package br.renan.renanwake.ring

import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PushupPhase

/** Cor do comando na tela: espere (amarelo), desça (azul), suba (verde). */
enum class CommandTone { WAIT, DOWN, UP }

/** O que a faixa de instrução manda fazer agora. [spoken] é o que a voz diz quando o comando muda. */
data class Command(val title: String, val detail: String?, val tone: CommandTone, val spoken: String)

/** Comando para o estado do contador. Função pura: a tela e a voz usam a mesma. */
fun command(state: CounterState): Command = when (state.phase) {
    PushupPhase.CALIBRATING ->
        Command("ESPERE", "Fique parado com os braços esticados", CommandTone.WAIT, "Espere")
    PushupPhase.NO_BODY ->
        Command("ESPERE", "Não vejo você: enquadre ombros e mãos", CommandTone.WAIT, "Espere")
    PushupPhase.UP ->
        Command("DESÇA", null, CommandTone.DOWN, "Desça")
    PushupPhase.DOWN ->
        if (state.depth >= 1f) Command("SUBA AGORA", null, CommandTone.UP, "Suba")
        else Command("DESÇA MAIS", null, CommandTone.DOWN, "Desça")
}
