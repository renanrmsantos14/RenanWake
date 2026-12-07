package br.renan.renanwake.pose

/** Quão funda a descida precisa ser para a flexão contar. [NORMAL] é o comportamento padrão do contador. */
enum class Rigor(val label: String, val description: String) {
    EASY("Fácil", "Aceita descida mais rasa"),
    NORMAL("Normal", "Peito perto do chão"),
    STRICT("Rígido", "Só conta descida completa"),
    ;

    fun counterConfig(): PushupCounter.Config = when (this) {
        EASY -> PushupCounter.Config(downRatio = 0.65f, deepRatio = 0.50f, maxElbowDownDeg = 125f)
        NORMAL -> PushupCounter.Config()
        STRICT -> PushupCounter.Config(downRatio = 0.50f, deepRatio = 0.35f, maxElbowDownDeg = 100f)
    }
}
