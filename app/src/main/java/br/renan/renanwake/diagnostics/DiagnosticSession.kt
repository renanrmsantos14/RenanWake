package br.renan.renanwake.diagnostics

import android.content.Context
import br.renan.renanwake.BuildConfig
import br.renan.renanwake.settings.Settings
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Abre o arquivo de diagnóstico de uma sessão de flexões (alarme ou treino); nulo se não der para
 * criar, e a sessão segue igual. [target] é a meta do alarme; no treino livre vale 0 (sem meta).
 */
fun openDiagnosticRecorder(context: Context, settings: Settings, target: Int): DiagnosticRecorder? = runCatching {
    val now = LocalDateTime.now()
    val file = DiagnosticStore(context).newFile(now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")))
    val header = DiagnosticCsv.header(
        BuildConfig.VERSION_NAME, settings.rigor.name, target,
        ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
    )
    DiagnosticRecorder(file, header)
}.getOrNull()
