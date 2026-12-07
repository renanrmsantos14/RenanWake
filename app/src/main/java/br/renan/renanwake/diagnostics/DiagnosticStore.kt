package br.renan.renanwake.diagnostics

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PoseFrame
import java.io.BufferedWriter
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Grava um alarme no arquivo de diagnóstico. Erros de disco são ignorados: o alarme não pode parar por isso. */
class DiagnosticRecorder(file: File, header: String) {
    private var writer: BufferedWriter? = runCatching { file.bufferedWriter().apply { write(header) } }.getOrNull()
    private var lastEventSeq = 0

    fun record(frame: PoseFrame, state: CounterState) {
        val newEvent = state.eventSeq != lastEventSeq
        lastEventSeq = state.eventSeq
        runCatching { writer?.write(DiagnosticCsv.line(frame, state, newEvent)) }
    }

    fun close() {
        runCatching { writer?.close() }
        writer = null
    }
}

/** Arquivos de diagnóstico em `files/diagnostics`; ficam só no aparelho até o usuário compartilhar. */
class DiagnosticStore(context: Context) {
    private val app = context.applicationContext
    private val dir = File(app.filesDir, "diagnostics")

    fun count(): Int = files().size

    /** Novo arquivo para um alarme; apaga os mais antigos além de [MAX_FILES]. [name] sem extensão. */
    fun newFile(name: String): File {
        dir.mkdirs()
        files().dropLast(MAX_FILES - 1).forEach { it.delete() }
        return File(dir, "$name.csv")
    }

    fun clear() {
        files().forEach { it.delete() }
    }

    /** Junta tudo num zip no cache e devolve o Intent de compartilhar, ou nulo se não há arquivos. */
    fun shareIntent(): Intent? {
        val files = files().ifEmpty { return null }
        val zip = File(app.cacheDir, "share").apply { mkdirs() }.resolve("renanwake-diagnostico.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            files.forEach { f ->
                out.putNextEntry(ZipEntry(f.name))
                f.inputStream().use { it.copyTo(out) }
                out.closeEntry()
            }
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.updates", zip)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/zip")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, "Compartilhar diagnóstico").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Do mais antigo para o mais novo (o nome começa pela data e hora). */
    private fun files(): List<File> =
        dir.listFiles { f -> f.extension == "csv" }?.sortedBy { it.name }.orEmpty()

    companion object {
        const val MAX_FILES = 20
    }
}
