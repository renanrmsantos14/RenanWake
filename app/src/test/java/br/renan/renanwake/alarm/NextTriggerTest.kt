package br.renan.renanwake.alarm

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextTriggerTest {
    private val zone = ZoneId.of("America/Sao_Paulo")

    // 2026-12-07 é uma segunda-feira.
    private fun at(day: Int, hour: Int, minute: Int, second: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, second, 0, zone)

    private fun alarm(hour: Int, minute: Int, days: Set<Int> = emptySet(), enabled: Boolean = true) =
        Alarm(id = 1, hour = hour, minute = minute, days = days, enabled = enabled)

    @Test
    fun alarmeUnicoAindaHojeDisparaHoje() {
        assertEquals(at(7, 18, 30), nextTrigger(alarm(18, 30), at(7, 10, 0)))
    }

    @Test
    fun alarmeUnicoJaPassadoDisparaAmanha() {
        assertEquals(at(8, 6, 0), nextTrigger(alarm(6, 0), at(7, 10, 0)))
    }

    @Test
    fun horaIgualAgoraVaiParaProximoDia() {
        assertEquals(at(8, 10, 0), nextTrigger(alarm(10, 0), at(7, 10, 0)))
    }

    @Test
    fun segundosDepoisDaHoraNaoDisparamDeNovoHoje() {
        assertEquals(at(14, 7, 0), nextTrigger(alarm(7, 0, setOf(1)), at(7, 7, 0, 1)))
    }

    @Test
    fun repetidoEscolheProximoDiaMarcado() {
        // Segunda 10:00; marcado quarta (3) e sexta (5): vai para quarta.
        assertEquals(at(9, 7, 0), nextTrigger(alarm(7, 0, setOf(3, 5)), at(7, 10, 0)))
    }

    @Test
    fun repetidoHojeAindaNaoPassouDisparaHoje() {
        assertEquals(at(7, 20, 0), nextTrigger(alarm(20, 0, setOf(1, 3)), at(7, 10, 0)))
    }

    @Test
    fun repetidoSoNaSemanaSeguinteQuandoHojeJaPassou() {
        assertEquals(at(14, 7, 0), nextTrigger(alarm(7, 0, setOf(1)), at(7, 10, 0)))
    }

    @Test
    fun virandoMesEAno() {
        val now = ZonedDateTime.of(2026, 12, 31, 23, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2027, 1, 1, 6, 0, 0, 0, zone), nextTrigger(alarm(6, 0), now))
    }

    @Test
    fun alarmeDesligadoNaoDispara() {
        assertNull(nextTrigger(alarm(7, 0, enabled = false), at(7, 1, 0)))
    }
}
