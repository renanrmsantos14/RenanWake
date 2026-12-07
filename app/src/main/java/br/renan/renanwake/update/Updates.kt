package br.renan.renanwake.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Versão publicada no GitHub: [build] é o N de `v0.0.N`, igual ao versionCode do APK. */
data class Release(val version: String, val build: Int, val apkUrl: String, val sha256Url: String)

/** O que o aviso de atualização mostra na lista de alarmes. */
sealed interface UpdateUi {
    val version: String

    data class Available(override val version: String) : UpdateUi
    data class Downloading(override val version: String, val progress: Float) : UpdateUi
    data class Failed(override val version: String) : UpdateUi
}

/**
 * Atualização por fora de loja: consulta o último release do GitHub, baixa o APK, confere o SHA-256
 * publicado junto e abre o instalador do Android (que ainda exige a mesma assinatura do app instalado).
 */
object Updates {
    private const val REPO = "renanrmsantos14/RenanWake"
    private const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"
    private const val DOWNLOAD_PREFIX = "https://github.com/$REPO/releases/download/"
    private const val TIMEOUT_MS = 15_000

    fun buildOf(tag: String): Int? =
        Regex("""^v0\.0\.(\d+)$""").find(tag)?.groupValues?.get(1)?.toIntOrNull()

    /** Monta o release a partir da tag e dos arquivos (nome → URL); só aceita links do próprio repositório. */
    fun release(tag: String, assets: Map<String, String>): Release? {
        val build = buildOf(tag) ?: return null
        val apk = assets.entries.firstOrNull { it.key.endsWith(".apk") } ?: return null
        val sha = assets["${apk.key}.sha256"] ?: return null
        if (!apk.value.startsWith(DOWNLOAD_PREFIX) || !sha.startsWith(DOWNLOAD_PREFIX)) return null
        return Release(tag.removePrefix("v"), build, apk.value, sha)
    }

    /** Primeiro campo de um arquivo `sha256sum`, em minúsculas; nulo se não for um SHA-256. */
    fun parseSha256(text: String): String? =
        text.trim().substringBefore(' ').lowercase().takeIf { Regex("^[0-9a-f]{64}$").matches(it) }

    private fun parse(json: String): Release? {
        val root = JSONObject(json)
        val array = root.getJSONArray("assets")
        val assets = (0 until array.length()).associate { i ->
            array.getJSONObject(i).let { it.getString("name") to it.getString("browser_download_url") }
        }
        return release(root.getString("tag_name"), assets)
    }

    /** Último release publicado; nulo sem internet ou se a resposta não for a esperada. */
    suspend fun latest(): Release? = withContext(Dispatchers.IO) {
        runCatching { parse(open(LATEST_URL).use { it.inputStream.readBytes().decodeToString() }) }.getOrNull()
    }

    /** Baixa o APK para o cache e devolve o arquivo só se o SHA-256 bater com o publicado. */
    suspend fun download(context: Context, release: Release, onProgress: (Float) -> Unit): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val expected = parseSha256(open(release.sha256Url).use { it.inputStream.readBytes().decodeToString() })
                    ?: return@runCatching null
                val dir = File(context.cacheDir, "updates").apply { deleteRecursively(); mkdirs() }
                val file = File(dir, "renanwake-${release.version}.apk")
                val digest = MessageDigest.getInstance("SHA-256")
                open(release.apkUrl).use { conn ->
                    val total = conn.contentLengthLong
                    var read = 0L
                    var lastPercent = -1
                    file.outputStream().use { out ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val n = conn.inputStream.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            digest.update(buffer, 0, n)
                            read += n
                            val percent = if (total > 0) (read * 100 / total).toInt() else 0
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent / 100f)
                            }
                        }
                    }
                }
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (actual == expected) file else null.also { file.delete() }
            }.getOrNull()
        }

    /** Abre o instalador do Android; a confirmação é do usuário. */
    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private class Connection(private val http: HttpURLConnection) : AutoCloseable {
        val inputStream get() = http.inputStream
        val contentLengthLong get() = http.contentLengthLong
        override fun close() = http.disconnect()
    }

    private fun open(url: String): Connection {
        val http = URL(url).openConnection() as HttpURLConnection
        http.connectTimeout = TIMEOUT_MS
        http.readTimeout = TIMEOUT_MS
        http.setRequestProperty("User-Agent", "RenanWake")
        http.setRequestProperty("Accept", "application/vnd.github+json, application/octet-stream")
        check(http.responseCode == 200) { "HTTP ${http.responseCode}" }
        return Connection(http)
    }
}
