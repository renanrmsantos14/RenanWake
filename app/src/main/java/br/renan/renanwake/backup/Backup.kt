package br.renan.renanwake.backup

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.alarm.AlarmStore
import br.renan.renanwake.history.HistoryStore
import br.renan.renanwake.history.Wake
import br.renan.renanwake.pose.Rigor
import br.renan.renanwake.settings.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Conteúdo de um arquivo de backup. */
data class BackupData(val alarms: List<Alarm>, val wakes: List<Wake>, val settings: Settings)

/** Backup em JSON de alarmes, histórico e configurações. Fica só no aparelho até o usuário compartilhar. */
object Backup {
    const val VERSION = 1

    /** Tamanho máximo aceito na restauração; um backup real tem poucos kB. */
    const val MAX_BYTES = 1_000_000

    /** Maior quantidade aceita num registro restaurado; acima disso os totais poderiam estourar. */
    const val MAX_PUSHUPS = 10_000
    private const val FILE_NAME = "renanwake-backup.json"

    fun encode(alarms: List<Alarm>, wakes: List<Wake>, settings: Settings): String =
        JSONObject()
            .put("version", VERSION)
            .put("alarms", JSONArray(AlarmStore.encode(alarms)))
            .put("history", JSONArray(HistoryStore.encode(wakes)))
            .put(
                "settings",
                JSONObject()
                    .put("rigor", settings.rigor.name)
                    .put("beep", settings.beep)
                    .put("voice", settings.voice)
                    .put("risingVolume", settings.risingVolume)
                    .put("vibration", settings.vibration)
                    .put("emergencyEnabled", settings.emergencyEnabled)
                    .put("emergencyProblems", settings.emergencyProblems)
                    .put("defaultPushups", settings.defaultPushups)
                    .put("diagnostics", settings.diagnostics)
                    .put("dailyGoal", settings.dailyGoal),
            )
            .toString()

    /** Nulo se o texto não é JSON, não tem a estrutura esperada ou é de uma versão desconhecida. */
    fun decode(json: String): BackupData? = runCatching {
        val root = JSONObject(json)
        if (root.getInt("version") != VERSION) return null
        val d = Settings()
        val s = root.getJSONObject("settings")
        val alarmsJson = root.getJSONArray("alarms")
        val historyJson = root.getJSONArray("history")
        val alarms = AlarmStore.decode(alarmsJson.toString())
        val wakes = HistoryStore.decode(historyJson.toString())
        // Os decodificadores devolvem lista vazia em item malformado: aqui isso recusa o arquivo inteiro.
        if (alarms.size != alarmsJson.length() || wakes.size != historyJson.length()) return null
        if (!alarms.all(::valid) || alarms.map { it.id }.toSet().size != alarms.size) return null
        if (wakes.any { it.pushups !in 0..MAX_PUSHUPS }) return null
        BackupData(
            alarms = alarms.map { a ->
                a.copy(soundUri = a.soundUri?.takeIf { it.startsWith("content://") || it.startsWith("android.resource://") })
            },
            wakes = wakes,
            settings = Settings(
                rigor = Rigor.entries.firstOrNull { it.name == s.optString("rigor") } ?: d.rigor,
                beep = s.optBoolean("beep", d.beep),
                voice = s.optBoolean("voice", d.voice),
                risingVolume = s.optBoolean("risingVolume", d.risingVolume),
                vibration = s.optBoolean("vibration", d.vibration),
                emergencyEnabled = s.optBoolean("emergencyEnabled", d.emergencyEnabled),
                emergencyProblems = s.optInt("emergencyProblems", d.emergencyProblems)
                    .coerceIn(Settings.EMERGENCY_PROBLEMS_RANGE),
                defaultPushups = s.optInt("defaultPushups", d.defaultPushups).coerceIn(Settings.PUSHUPS_RANGE),
                diagnostics = s.optBoolean("diagnostics", d.diagnostics),
                dailyGoal = s.optInt("dailyGoal", d.dailyGoal).coerceIn(Settings.DAILY_GOAL_RANGE),
            ),
        )
    }.getOrNull()

    /** Alarme com hora, dias e flexões dentro das faixas que o app aceita. */
    private fun valid(a: Alarm): Boolean =
        a.hour in 0..23 && a.minute in 0..59 && a.days.all { it in 1..7 } && a.pushups in Settings.PUSHUPS_RANGE

    /** Grava o backup no cache e devolve o Intent de compartilhar. */
    fun shareIntent(context: Context, json: String): Intent {
        val app = context.applicationContext
        val file = File(app.cacheDir, "share").apply { mkdirs() }.resolve(FILE_NAME)
        file.writeText(json)
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.updates", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, "Exportar backup").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
