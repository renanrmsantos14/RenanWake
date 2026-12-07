package br.renan.renanwake.ring

import kotlin.random.Random

/** Conta da Emergência, para fazer de cabeça em alguns segundos: a × b + c (ex.: 17 × 6 + 28). */
data class EmergencyProblem(val a: Int, val b: Int, val c: Int) {
    val answer: Int get() = a * b + c
    val text: String get() = "$a × $b + $c"

    companion object {
        fun random(random: Random = Random.Default) =
            EmergencyProblem(random.nextInt(12, 20), random.nextInt(3, 10), random.nextInt(11, 50))
    }
}
