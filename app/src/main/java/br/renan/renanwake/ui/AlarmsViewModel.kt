package br.renan.renanwake.ui

import br.renan.renanwake.backup.Backup
import br.renan.renanwake.diagnostics.DiagnosticStore
import br.renan.renanwake.history.HistoryStore
import br.renan.renanwake.settings.Settings
import br.renan.renanwake.settings.SettingsStore
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import br.renan.renanwake.history.Source
import br.renan.renanwake.history.Stats
import br.renan.renanwake.history.StatsUi
import br.renan.renanwake.history.StreakUi
import br.renan.renanwake.history.Wake
import br.renan.renanwake.history.Streaks
import java.time.LocalDate
import java.time.LocalTime
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.alarm.AlarmScheduler
import br.renan.renanwake.alarm.AlarmStore
import br.renan.renanwake.permissions.PermissionStatus
import br.renan.renanwake.BuildConfig
import br.renan.renanwake.permissions.Permissions
import br.renan.renanwake.update.Release
import br.renan.renanwake.update.UpdateUi
import br.renan.renanwake.update.Updates
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Rascunho do alarme aberto na tela de edição. */
data class Editor(val alarm: Alarm, val isNew: Boolean)

class AlarmsViewModel(app: Application) : AndroidViewModel(app) {
    private val store = AlarmStore(app)
    private val historyStore = HistoryStore(app)
    private val settingsStore = SettingsStore(app)
    private val diagnosticStore = DiagnosticStore(app)

    val settings: StateFlow<Settings> =
        settingsStore.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    private val _diagnosticsCount = MutableStateFlow(0)
    val diagnosticsCount: StateFlow<Int> = _diagnosticsCount.asStateFlow()

    private val _updateMessage = MutableStateFlow<String?>(null)
    val updateMessage: StateFlow<String?> = _updateMessage.asStateFlow()

    val alarms: StateFlow<List<Alarm>> =
        store.alarms.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Reconferido quando o app volta à frente, para a sequência virar o dia junto.
    private val today = MutableStateFlow(LocalDate.now())

    /** O dia que as telas consideram "hoje"; o mesmo usado em [streak] e [stats]. */
    val day: StateFlow<LocalDate> = today

    val streak: StateFlow<StreakUi> = combine(historyStore.wakes, today) { wakes, day ->
        Streaks.ui(wakes, day)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Streaks.ui(emptySet(), LocalDate.now()))

    /** Todos os registros, do mais antigo para o mais novo. */
    val wakes: StateFlow<List<Wake>> =
        historyStore.wakes.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Totais do dia, semana, mês e geral; viram o dia junto com [today]. */
    val stats: StateFlow<StatsUi> = combine(historyStore.wakes, today) { list, day ->
        Stats.summary(list, day)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Stats.summary(emptyList(), LocalDate.now()))

    /** Lança [pushups] flexões feitas fora do app, com a hora de agora e origem manual. */
    fun addManual(pushups: Int) {
        if (pushups !in 1..500) return
        viewModelScope.launch {
            val time = LocalTime.now().let { "%02d:%02d".format(it.hour, it.minute) }
            historyStore.add(Wake(LocalDate.now(), time, pushups, Source.MANUAL))
        }
    }

    /** Exclui um registro; totais e sequência se recalculam sozinhos. */
    fun removeWake(wake: Wake) {
        viewModelScope.launch { historyStore.remove(wake) }
    }

    private val _editor = MutableStateFlow<Editor?>(null)
    val editor: StateFlow<Editor?> = _editor.asStateFlow()

    private val _permissions = MutableStateFlow(Permissions.check(app))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _update = MutableStateFlow<UpdateUi?>(null)
    val update: StateFlow<UpdateUi?> = _update.asStateFlow()
    private var release: Release? = null
    private var lastUpdateCheck = 0L

    init {
        checkUpdate()
    }

    fun refreshPermissions() {
        _permissions.value = Permissions.check(getApplication())
        today.value = LocalDate.now()
        checkUpdate()
    }

    /** Consulta o GitHub ao abrir o app e, com ele aberto, no máximo uma vez por hora. */
    private fun checkUpdate() {
        val now = SystemClock.elapsedRealtime()
        if (lastUpdateCheck != 0L && now - lastUpdateCheck < UPDATE_CHECK_EVERY_MS) return
        lastUpdateCheck = now
        viewModelScope.launch {
            val latest = Updates.latest() ?: return@launch
            if (latest.build > BuildConfig.VERSION_CODE && _update.value !is UpdateUi.Downloading) {
                release = latest
                _update.value = UpdateUi.Available(latest.version)
            }
        }
    }

    /** Baixa a versão nova e abre o instalador do Android. */
    fun installUpdate() {
        val target = release ?: return
        if (_update.value is UpdateUi.Downloading) return
        _update.value = UpdateUi.Downloading(target.version, 0f)
        viewModelScope.launch {
            val apk = Updates.download(getApplication(), target) {
                _update.value = UpdateUi.Downloading(target.version, it)
            }
            if (apk == null) {
                _update.value = UpdateUi.Failed(target.version)
            } else {
                _update.value = UpdateUi.Available(target.version)
                Updates.install(getApplication(), apk)
            }
        }
    }

    fun newAlarm() {
        _editor.value = Editor(
            Alarm(id = 0, hour = 7, minute = 0, pushups = settings.value.defaultPushups),
            isNew = true,
        )
    }

    fun edit(alarm: Alarm) {
        _editor.value = Editor(alarm, isNew = false)
    }

    fun updateDraft(transform: (Alarm) -> Alarm) {
        _editor.value = _editor.value?.let { it.copy(alarm = transform(it.alarm)) }
    }

    fun closeEditor() {
        _editor.value = null
    }

    fun saveDraft() {
        val draft = _editor.value ?: return
        _editor.value = null
        viewModelScope.launch {
            val saved = store.upsert(draft.alarm.copy(enabled = true))
            AlarmScheduler.schedule(getApplication(), saved)
        }
    }

    fun deleteDraft() {
        val draft = _editor.value ?: return
        _editor.value = null
        if (draft.isNew) return
        viewModelScope.launch {
            AlarmScheduler.cancel(getApplication(), draft.alarm.id)
            store.delete(draft.alarm.id)
        }
    }

    fun setEnabled(alarm: Alarm, enabled: Boolean) {
        viewModelScope.launch {
            val saved = store.upsert(alarm.copy(enabled = enabled))
            AlarmScheduler.schedule(getApplication(), saved)
        }
    }

    fun updateSettings(new: Settings) {
        viewModelScope.launch { settingsStore.update { new } }
    }

    /** Recontagem das gravações; chamada ao abrir as Configurações e depois de apagar. */
    fun refreshDiagnosticsCount() {
        viewModelScope.launch { _diagnosticsCount.value = withContext(Dispatchers.IO) { diagnosticStore.count() } }
    }

    fun clearDiagnostics() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { diagnosticStore.clear() }
            refreshDiagnosticsCount()
        }
    }

    /** Intent de compartilhar o zip de diagnóstico (nulo sem gravações); a tela abre a folha. */
    suspend fun shareDiagnostics(): Intent? = withContext(Dispatchers.IO) { diagnosticStore.shareIntent() }

    /** Intent de compartilhar o arquivo de backup com o estado atual. */
    suspend fun exportBackup(): Intent = withContext(Dispatchers.IO) {
        val json = Backup.encode(store.all(), historyStore.wakes.first(), settingsStore.current())
        Backup.shareIntent(getApplication(), json)
    }

    /** Lê o backup em [uri] e substitui alarmes, histórico e configurações. Devolve false se o arquivo não vale. */
    suspend fun importBackup(uri: Uri): Boolean {
        val app = getApplication<Application>()
        val data = withContext(Dispatchers.IO) {
            runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    val bytes = ByteArray(Backup.MAX_BYTES + 1)
                    var size = 0
                    while (size < bytes.size) {
                        val n = input.read(bytes, size, bytes.size - size)
                        if (n < 0) break
                        size += n
                    }
                    if (size > Backup.MAX_BYTES) null else String(bytes, 0, size)
                }
            }.getOrNull()
        }?.let(Backup::decode) ?: return false
        store.all().forEach { AlarmScheduler.cancel(app, it.id) }
        store.update { data.alarms }
        historyStore.replace(data.wakes)
        settingsStore.update { data.settings }
        AlarmScheduler.rescheduleAll(app, data.alarms)
        return true
    }

    /** Procura atualização agora, sem o limite de uma hora. */
    fun checkUpdateNow() {
        viewModelScope.launch {
            val latest = Updates.latest()
            _updateMessage.value = when {
                latest == null -> "Não deu para consultar. Confira a internet."
                latest.build > BuildConfig.VERSION_CODE -> {
                    release = latest
                    if (_update.value !is UpdateUi.Downloading) _update.value = UpdateUi.Available(latest.version)
                    "Versão nova: v${latest.version}"
                }
                else -> "Você está na versão mais recente"
            }
        }
    }

    private companion object {
        const val UPDATE_CHECK_EVERY_MS = 60 * 60 * 1000L
    }
}
