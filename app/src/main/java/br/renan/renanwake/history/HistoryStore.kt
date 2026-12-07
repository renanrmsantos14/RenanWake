package br.renan.renanwake.history

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import br.renan.renanwake.alarm.wakeDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Histórico local dos alarmes desligados (dia, hora, flexões; 0 = Emergência). Nada sai do aparelho. */
class HistoryStore(context: Context) {
    private val dataStore = context.applicationContext.wakeDataStore
    private val key = stringPreferencesKey("history")

    val wakes: Flow<List<Wake>> = dataStore.data.map { decode(it[key]) }

    /** Grava e devolve o histórico já com o novo registro. */
    suspend fun add(wake: Wake): List<Wake> {
        dataStore.edit { prefs ->
            prefs[key] = encode((decode(prefs[key]) + wake).takeLast(MAX_ENTRIES))
        }
        return wakes.first()
    }

    /** Troca o histórico inteiro (restauração de backup), respeitando o limite. */
    suspend fun replace(list: List<Wake>) {
        dataStore.edit { prefs -> prefs[key] = encode(list.takeLast(MAX_ENTRIES)) }
    }

    companion object {
        // Pouco mais de um ano de alarmes diários.
        const val MAX_ENTRIES = 400

        fun encode(list: List<Wake>): String = JSONArray().apply {
            list.forEach { w ->
                put(JSONObject().put("d", w.date.toString()).put("t", w.time).put("n", w.pushups))
            }
        }.toString()

        fun decode(json: String?): List<Wake> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(json)
                (0 until array.length()).map { i ->
                    val o = array.getJSONObject(i)
                    Wake(LocalDate.parse(o.getString("d")), o.getString("t"), o.getInt("n"))
                }
            }.getOrDefault(emptyList())
        }
    }
}
