package br.renan.renanwake.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import br.renan.renanwake.alarm.DEFAULT_PUSHUPS
import br.renan.renanwake.alarm.wakeDataStore
import br.renan.renanwake.pose.Rigor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Preferências do app. Os valores padrão são o comportamento de antes de existir a tela de Configurações. */
data class Settings(
    val rigor: Rigor = Rigor.NORMAL,
    /** Bipes de etapa: corpo identificado, desceu o suficiente, flexão contada. */
    val beep: Boolean = true,
    /** Voz do sistema diz os comandos (Desça, Suba) e a contagem. */
    val voice: Boolean = false,
    /** O alarme começa baixo e chega ao máximo em [RISING_VOLUME_MS]. */
    val risingVolume: Boolean = false,
    val vibration: Boolean = false,
    val emergencyEnabled: Boolean = true,
    val emergencyProblems: Int = 5,
    /** Flexões de um alarme novo. */
    val defaultPushups: Int = DEFAULT_PUSHUPS,
    /** Grava os números das poses de cada alarme para medir a contagem. */
    val diagnostics: Boolean = false,
    /** Meta de flexões por dia, só para o anel do dia. */
    val dailyGoal: Int = 30,
) {
    companion object {
        val EMERGENCY_PROBLEMS_RANGE = 3..10
        val PUSHUPS_RANGE = 1..50
        val DAILY_GOAL_RANGE = 10..500
        const val RISING_VOLUME_MS = 30_000L
    }
}

class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.wakeDataStore

    val settings: Flow<Settings> = dataStore.data.map(::read)

    suspend fun current(): Settings = settings.first()

    suspend fun update(transform: (Settings) -> Settings) {
        dataStore.edit { prefs ->
            val s = transform(read(prefs))
            prefs[RIGOR] = s.rigor.name
            prefs[BEEP] = s.beep
            prefs[VOICE] = s.voice
            prefs[RISING_VOLUME] = s.risingVolume
            prefs[VIBRATION] = s.vibration
            prefs[EMERGENCY_ENABLED] = s.emergencyEnabled
            prefs[EMERGENCY_PROBLEMS] = s.emergencyProblems.coerceIn(Settings.EMERGENCY_PROBLEMS_RANGE)
            prefs[DEFAULT_PUSHUPS_KEY] = s.defaultPushups.coerceIn(Settings.PUSHUPS_RANGE)
            prefs[DIAGNOSTICS] = s.diagnostics
            prefs[DAILY_GOAL] = s.dailyGoal.coerceIn(Settings.DAILY_GOAL_RANGE)
        }
    }

    private fun read(prefs: Preferences): Settings {
        val d = Settings()
        return Settings(
            rigor = prefs[RIGOR]?.let { name -> Rigor.entries.firstOrNull { it.name == name } } ?: d.rigor,
            beep = prefs[BEEP] ?: d.beep,
            voice = prefs[VOICE] ?: d.voice,
            risingVolume = prefs[RISING_VOLUME] ?: d.risingVolume,
            vibration = prefs[VIBRATION] ?: d.vibration,
            emergencyEnabled = prefs[EMERGENCY_ENABLED] ?: d.emergencyEnabled,
            emergencyProblems = (prefs[EMERGENCY_PROBLEMS] ?: d.emergencyProblems).coerceIn(Settings.EMERGENCY_PROBLEMS_RANGE),
            defaultPushups = (prefs[DEFAULT_PUSHUPS_KEY] ?: d.defaultPushups).coerceIn(Settings.PUSHUPS_RANGE),
            diagnostics = prefs[DIAGNOSTICS] ?: d.diagnostics,
            dailyGoal = (prefs[DAILY_GOAL] ?: d.dailyGoal).coerceIn(Settings.DAILY_GOAL_RANGE),
        )
    }

    private companion object {
        val RIGOR = stringPreferencesKey("settings.rigor")
        val BEEP = booleanPreferencesKey("settings.beep")
        val VOICE = booleanPreferencesKey("settings.voice")
        val RISING_VOLUME = booleanPreferencesKey("settings.risingVolume")
        val VIBRATION = booleanPreferencesKey("settings.vibration")
        val EMERGENCY_ENABLED = booleanPreferencesKey("settings.emergencyEnabled")
        val EMERGENCY_PROBLEMS = intPreferencesKey("settings.emergencyProblems")
        val DEFAULT_PUSHUPS_KEY = intPreferencesKey("settings.defaultPushups")
        val DIAGNOSTICS = booleanPreferencesKey("settings.diagnostics")
        val DAILY_GOAL = intPreferencesKey("settings.dailyGoal")
    }
}
