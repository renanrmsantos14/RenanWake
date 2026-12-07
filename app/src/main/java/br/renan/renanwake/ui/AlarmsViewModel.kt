package br.renan.renanwake.ui

import br.renan.renanwake.history.HistoryStore
import br.renan.renanwake.history.StreakUi
import br.renan.renanwake.history.Streaks
import java.time.LocalDate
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Rascunho do alarme aberto na tela de edição. */
data class Editor(val alarm: Alarm, val isNew: Boolean)

class AlarmsViewModel(app: Application) : AndroidViewModel(app) {
    private val store = AlarmStore(app)

    val alarms: StateFlow<List<Alarm>> =
        store.alarms.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Reconferido quando o app volta à frente, para a sequência virar o dia junto.
    private val today = MutableStateFlow(LocalDate.now())

    val streak: StateFlow<StreakUi> = combine(HistoryStore(app).wakes, today) { wakes, day ->
        Streaks.ui(wakes, day)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Streaks.ui(emptySet(), LocalDate.now()))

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
        _editor.value = Editor(Alarm(id = 0, hour = 7, minute = 0), isNew = true)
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

    private companion object {
        const val UPDATE_CHECK_EVERY_MS = 60 * 60 * 1000L
    }
}
