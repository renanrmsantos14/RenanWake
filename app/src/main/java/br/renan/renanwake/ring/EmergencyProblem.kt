package br.renan.renanwake.ring

import kotlin.random.Random

/** Conta difícil da Emergência: a × b − c, com a e b de 2 dígitos e c de 3. */
data class EmergencyProblem(val a: Int, val b: Int, val c: Int) {
    val answer: Int get() = a * b - c
    val text: String get() = "$a × $b − $c"

    companion object {
        // a, b >= 21 => a*b >= 441 > c máximo (399): a resposta é sempre positiva.
        fun random(random: Random = Random.Default) =
            EmergencyProblem(random.nextInt(21, 60), random.nextInt(21, 60), random.nextInt(100, 400))
    }
}
