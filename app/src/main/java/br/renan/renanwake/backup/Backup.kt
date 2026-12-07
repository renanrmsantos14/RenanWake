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
                    .put("diagnostics", settings.diagnostics),
            )
            .toString()

    /** Nulo se o texto não é JSON, não tem a estrutura esperada ou é de uma versão desconhecida. */
    fun decode(json: String): BackupData? = runCatching {
        val root = JSONObject(json)
        if (root.getInt("version") != VERSION) return null
        val d = Settings()
        val s = root.getJSONObject("settings")
        BackupData(
            alarms = AlarmStore.decode(root.getJSONArray("alarms").toString()),
            wakes = HistoryStore.decode(root.getJSONArray("history").toString()),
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
            ),
        )
    }.getOrNull()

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
