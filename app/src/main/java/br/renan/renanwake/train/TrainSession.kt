package br.renan.renanwake.train

import br.renan.renanwake.history.Source
import br.renan.renanwake.history.Wake
import java.time.LocalDate
import java.time.LocalTime

/** Registro de um treino livre ao terminar; nulo com 0 flexões (nada a gravar). Função pura. */
fun trainingWake(reps: Int, date: LocalDate, time: LocalTime): Wake? =
    if (reps <= 0) null else Wake(date, "%02d:%02d".format(time.hour, time.minute), reps, Source.TRAINING)

/** Meta que o contador do treino nunca atinge: ele só termina quando a pessoa toca em "Terminar". */
const val TRAIN_TARGET = Int.MAX_VALUE
