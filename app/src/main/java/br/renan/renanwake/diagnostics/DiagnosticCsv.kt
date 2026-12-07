package br.renan.renanwake.diagnostics

import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.Point
import br.renan.renanwake.pose.PoseFrame
import java.util.Locale

/**
 * Formato do arquivo de diagnóstico: só números, sem imagem.
 *
 * Linhas com `#` no começo são cabeçalho. Cada quadro é uma linha: tempo em ms, depois x, y e
 * confiança de nariz, ombros, cotovelos e pulsos (esquerdo antes do direito; vazio = ponto ausente),
 * e por fim o que o contador concluiu: fase, flexões contadas, profundidade e o evento do quadro.
 * As 22 primeiras colunas são as mesmas do replay usado nos testes do contador.
 */
object DiagnosticCsv {
    const val COLUMNS = "ts,nose,lShoulder,rShoulder,lElbow,rElbow,lWrist,rWrist (x,y,conf cada),phase,reps,depth,event"

    fun header(version: String, rigor: String, target: Int, startedAt: String): String =
        "# renanwake $version\n# rigor=$rigor target=$target started=$startedAt\n# $COLUMNS\n"

    /** [newEvent]: só preenche a coluna de evento no quadro em que ele aconteceu. */
    fun line(frame: PoseFrame, state: CounterState, newEvent: Boolean): String = buildString {
        append(frame.timestampMs)
        listOf(
            frame.nose, frame.leftShoulder, frame.rightShoulder,
            frame.leftElbow, frame.rightElbow, frame.leftWrist, frame.rightWrist,
        ).forEach { point(it) }
        append(',').append(state.phase.name)
        append(',').append(state.reps)
        append(',').append(String.format(Locale.US, "%.2f", state.depth))
        append(',').append(if (newEvent) state.event?.name.orEmpty() else "")
        append('\n')
    }

    private fun StringBuilder.point(p: Point?) {
        if (p == null) {
            append(",,,")
        } else {
            append(String.format(Locale.US, ",%.1f,%.1f,%.3f", p.x, p.y, p.confidence))
        }
    }
}
