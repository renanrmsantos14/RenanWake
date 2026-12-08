package br.renan.renanwake.backup

import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.history.Source
import br.renan.renanwake.history.Wake
import br.renan.renanwake.pose.Rigor
import br.renan.renanwake.settings.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

// org.json só funciona de verdade sob Robolectric.
@RunWith(RobolectricTestRunner::class)
class BackupTest {
    private val alarms = listOf(
        Alarm(id = 1, hour = 6, minute = 30, days = setOf(1, 3, 5), enabled = true, soundUri = "content://som/1", pushups = 12),
        Alarm(id = 4, hour = 22, minute = 5, days = emptySet(), enabled = false, soundUri = null, pushups = 3),
    )
    private val wakes = listOf(
        Wake(LocalDate.of(2026, 12, 5), "06:31", 12),
        Wake(LocalDate.of(2026, 12, 6), "06:30", 0),
        Wake(LocalDate.of(2026, 12, 6), "12:00", 25, Source.TRAINING),
        Wake(LocalDate.of(2026, 12, 7), "20:00", 9, Source.MANUAL),
    )
    private val settings = Settings(
        rigor = Rigor.STRICT,
        beep = false,
        voice = true,
        risingVolume = true,
        vibration = true,
        emergencyEnabled = false,
        emergencyProblems = 8,
        defaultPushups = 20,
        diagnostics = true,
        dailyGoal = 80,
    )

    @Test
    fun idaEVoltaMantemTudo() {
        val data = Backup.decode(Backup.encode(alarms, wakes, settings))
        assertNotNull(data)
        assertEquals(alarms, data!!.alarms)
        assertEquals(wakes, data.wakes)
        assertEquals(settings, data.settings)
    }

    @Test
    fun backupAntigoSemOrigemESemMetaRestauraComPadrao() {
        val old = """{"version":1,"alarms":[],"history":[{"d":"2026-12-05","t":"06:31","n":12}],""" +
            """"settings":{"rigor":"NORMAL"}}"""
        val data = Backup.decode(old)
        assertNotNull(data)
        assertEquals(listOf(Wake(LocalDate.of(2026, 12, 5), "06:31", 12, Source.ALARM)), data!!.wakes)
        assertEquals(Settings().dailyGoal, data.settings.dailyGoal)
    }

    @Test
    fun metaDiariaForaDeFaixaEAjustada() {
        val json = Backup.encode(alarms, wakes, settings).replace("\"dailyGoal\":80", "\"dailyGoal\":9999")
        assertEquals(Settings.DAILY_GOAL_RANGE.last, Backup.decode(json)!!.settings.dailyGoal)
    }

    @Test
    fun jsonInvalidoDevolveNulo() {
        assertNull(Backup.decode("isso não é json"))
        assertNull(Backup.decode(""))
        assertNull(Backup.decode("{}"))
    }

    @Test
    fun versaoDesconhecidaDevolveNulo() {
        val json = Backup.encode(alarms, wakes, settings).replace("\"version\":1", "\"version\":99")
        assertNull(Backup.decode(json))
    }

    @Test
    fun alarmeForaDeFaixaOuMalformadoRecusaOArquivoInteiro() {
        val ok = Backup.encode(listOf(Alarm(id = 1, hour = 6, minute = 30, pushups = 10)), emptyList(), Settings())
        assertNotNull(Backup.decode(ok))
        assertNull(Backup.decode(ok.replace("\"hour\":6", "\"hour\":25")))
        assertNull(Backup.decode(ok.replace("\"pushups\":10", "\"pushups\":100000")))
        assertNull(Backup.decode(ok.replace("\"minute\":30", "\"minuto\":30")))
    }

    @Test
    fun backupComQuantidadeAbsurdaERecusado() {
        val json = """{"version":1,"alarms":[],"history":[{"d":"2026-12-07","t":"06:00","n":2147483647}],"settings":{}}"""
        assertNull(Backup.decode(json))
    }
}
