package br.renan.renanwake.alarm

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.alarmDataStore by preferencesDataStore(name = "renanwake")

/** Persistência dos alarmes: uma lista em JSON dentro do DataStore. */
class AlarmStore(context: Context) {
    private val dataStore = context.applicationContext.alarmDataStore
    private val key = stringPreferencesKey("alarms")

    val alarms: Flow<List<Alarm>> = dataStore.data.map { decode(it[key]) }

    suspend fun all(): List<Alarm> = alarms.first()

    suspend fun update(transform: (List<Alarm>) -> List<Alarm>) {
        dataStore.edit { prefs ->
            prefs[key] = encode(transform(decode(prefs[key])))
        }
    }

    /** Insere (id 0) ou atualiza e devolve o alarme salvo, já com id. */
    suspend fun upsert(alarm: Alarm): Alarm {
        var saved = alarm
        update { list ->
            val id = if (alarm.id == 0) (list.maxOfOrNull { it.id } ?: 0) + 1 else alarm.id
            saved = alarm.copy(id = id)
            if (list.any { it.id == id }) list.map { if (it.id == id) saved else it } else list + saved
        }
        return saved
    }

    suspend fun delete(id: Int) = update { list -> list.filterNot { it.id == id } }

    companion object {
        fun encode(list: List<Alarm>): String = JSONArray().apply {
            list.forEach { a ->
                put(
                    JSONObject()
                        .put("id", a.id)
                        .put("hour", a.hour)
                        .put("minute", a.minute)
                        .put("days", JSONArray(a.days.sorted()))
                        .put("enabled", a.enabled)
                        .put("soundUri", a.soundUri ?: JSONObject.NULL)
                        .put("pushups", a.pushups),
                )
            }
        }.toString()

        fun decode(json: String?): List<Alarm> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(json)
                (0 until array.length()).map { i ->
                    val o = array.getJSONObject(i)
                    val days = o.getJSONArray("days")
                    Alarm(
                        id = o.getInt("id"),
                        hour = o.getInt("hour"),
                        minute = o.getInt("minute"),
                        days = (0 until days.length()).map { days.getInt(it) }.toSet(),
                        enabled = o.getBoolean("enabled"),
                        soundUri = if (o.isNull("soundUri")) null else o.getString("soundUri"),
                        pushups = o.optInt("pushups", DEFAULT_PUSHUPS),
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
