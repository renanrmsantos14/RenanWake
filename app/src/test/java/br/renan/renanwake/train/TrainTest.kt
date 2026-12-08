package br.renan.renanwake.train

import br.renan.renanwake.history.Source
import br.renan.renanwake.history.Wake
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TrainTest {
    private val day = LocalDate.of(2026, 12, 8)

    @Test
    fun zeroFlexoesNaoGrava() {
        assertNull(trainingWake(0, day, LocalTime.of(7, 5)))
    }

    @Test
    fun umaOuMaisGravaComOrigemTreino() {
        assertEquals(Wake(day, "07:05", 1, Source.TRAINING), trainingWake(1, day, LocalTime.of(7, 5, 59)))
        assertEquals(Wake(day, "18:30", 23, Source.TRAINING), trainingWake(23, day, LocalTime.of(18, 30)))
    }

    @Test
    fun metaDoTreinoNuncaEhAtingida() {
        assertEquals(Int.MAX_VALUE, TRAIN_TARGET)
    }
}
