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

/** Histórico local de flexões (dia, hora, quantidade, origem; 0 = Emergência). Nada sai do aparelho. */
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

    /** Remove a última ocorrência igual a [wake] e devolve o histórico novo. */
    suspend fun remove(wake: Wake): List<Wake> {
        dataStore.edit { prefs ->
            val list = decode(prefs[key]).toMutableList()
            val i = list.lastIndexOf(wake)
            if (i >= 0) list.removeAt(i)
            prefs[key] = encode(list)
        }
        return wakes.first()
    }

    /** Troca o histórico inteiro (restauração de backup), respeitando o limite. */
    suspend fun replace(list: List<Wake>) {
        dataStore.edit { prefs -> prefs[key] = encode(list.takeLast(MAX_ENTRIES)) }
    }

    companion object {
        // Vários anos de alarmes, treinos e lançamentos diários.
        const val MAX_ENTRIES = 5000

        fun encode(list: List<Wake>): String = JSONArray().apply {
            list.forEach { w ->
                put(JSONObject().put("d", w.date.toString()).put("t", w.time).put("n", w.pushups).put("s", w.source.code))
            }
        }.toString()

        fun decode(json: String?): List<Wake> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(json)
                (0 until array.length()).map { i ->
                    val o = array.getJSONObject(i)
                    Wake(LocalDate.parse(o.getString("d")), o.getString("t"), o.getInt("n"), Source.fromCode(if (o.has("s")) o.getString("s") else null))
                }
            }.getOrDefault(emptyList())
        }
    }
}
