package br.renan.renanwake.history

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

// org.json só funciona de verdade sob Robolectric.
@RunWith(RobolectricTestRunner::class)
class HistoryStoreTest {
    private val day = LocalDate.of(2026, 12, 7)

    @Test
    fun idaEVoltaMantemAsTresOrigens() {
        val list = listOf(
            Wake(day, "06:30", 12, Source.ALARM),
            Wake(day, "12:00", 20, Source.TRAINING),
            Wake(day, "20:00", 8, Source.MANUAL),
            Wake(day, "06:31", 0, Source.ALARM),
        )
        assertEquals(list, HistoryStore.decode(HistoryStore.encode(list)))
    }

    @Test
    fun jsonAntigoSemOrigemViraAlarme() {
        val old = """[{"d":"2026-12-07","t":"06:30","n":12}]"""
        assertEquals(listOf(Wake(day, "06:30", 12, Source.ALARM)), HistoryStore.decode(old))
    }

    @Test
    fun itemMalformadoDevolveListaVazia() {
        val bad = """[{"d":"2026-12-07","t":"06:30","n":12},{"d":"x"}]"""
        assertEquals(emptyList<Wake>(), HistoryStore.decode(bad))
    }
}
