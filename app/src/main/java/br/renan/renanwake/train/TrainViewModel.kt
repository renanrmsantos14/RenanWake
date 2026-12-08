package br.renan.renanwake.train

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.renan.renanwake.diagnostics.DiagnosticRecorder
import br.renan.renanwake.diagnostics.openDiagnosticRecorder
import br.renan.renanwake.history.HistoryStore
import br.renan.renanwake.history.Stats
import br.renan.renanwake.history.Streaks
import br.renan.renanwake.history.Wake
import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PoseFrame
import br.renan.renanwake.pose.PushupCounter
import br.renan.renanwake.pose.PushupPhase
import br.renan.renanwake.ring.DoneUi
import br.renan.renanwake.ring.PoseUi
import br.renan.renanwake.ring.RingState
import br.renan.renanwake.settings.Settings
import br.renan.renanwake.settings.SettingsStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

/** Estado do treino livre. As chamadas de pose chegam na thread principal. */
class TrainViewModel(app: Application) : AndroidViewModel(app) {
    private val history = HistoryStore(app)

    /** Nulo até as configurações carregarem; quadros de pose que chegam antes são ignorados. */
    private var counter: PushupCounter? = null
    private var recorder: DiagnosticRecorder? = null

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _counterState = MutableStateFlow(
        CounterState(reps = 0, target = TRAIN_TARGET, phase = PushupPhase.CALIBRATING, done = false, hint = null),
    )
    val counterState: StateFlow<CounterState> = _counterState.asStateFlow()

    private val _pose = MutableStateFlow<PoseUi?>(null)
    val pose: StateFlow<PoseUi?> = _pose.asStateFlow()

    private val _cameraGranted = MutableStateFlow(false)
    val cameraGranted: StateFlow<Boolean> = _cameraGranted.asStateFlow()

    private val _cameraError = MutableStateFlow<String?>(null)
    val cameraError: StateFlow<String?> = _cameraError.asStateFlow()

    /** Verdadeiro depois de "Terminar": a câmera sai e os quadros de pose são ignorados. */
    private val _ended = MutableStateFlow(false)
    val ended: StateFlow<Boolean> = _ended.asStateFlow()

    private val _done = MutableStateFlow<DoneUi?>(null)
    val done: StateFlow<DoneUi?> = _done.asStateFlow()

    /** Verdadeiro quando a tela deve fechar (0 flexões, alarme tocando ou fim da gravação sem resumo). */
    private val _exit = MutableStateFlow(false)
    val exit: StateFlow<Boolean> = _exit.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = runCatching { SettingsStore(app).current() }.getOrDefault(Settings())
            _settings.value = loaded
            if (loaded.diagnostics && !_ended.value) recorder = openDiagnosticRecorder(app, loaded, target = 0)
            counter = PushupCounter(TRAIN_TARGET, loaded.rigor.counterConfig())
        }
        // O alarme tem prioridade sobre a câmera: grava o que já contou e fecha, sem resumo.
        viewModelScope.launch {
            while (!_ended.value) {
                if (RingState.active) finish(showSummary = false)
                delay(1000)
            }
        }
    }

    fun setCameraGranted(granted: Boolean) {
        _cameraGranted.value = granted
    }

    fun onCameraError(message: String) {
        _cameraError.value = message
    }

    fun onPose(frame: PoseFrame, width: Int, height: Int) {
        if (_ended.value) return
        val counter = counter ?: return
        _pose.value = PoseUi(frame, width, height)
        val state = counter.onFrame(frame)
        _counterState.value = state
        recorder?.record(frame, state)
    }

    /**
     * Termina o treino. Com 1+ flexão grava o registro (e, com [showSummary], mostra o concluído);
     * com 0, fecha sem gravar nada.
     */
    fun finish(showSummary: Boolean = true) {
        if (_ended.value) return
        _ended.value = true
        recorder?.close()
        recorder = null
        val today = LocalDate.now()
        val wake = trainingWake(_counterState.value.reps, today, LocalTime.now())
        if (wake == null) {
            _exit.value = true
            return
        }
        viewModelScope.launch {
            // Se a gravação falhar, o resumo aparece igual, só com o que se sabe.
            val wakes = record(wake) ?: listOf(wake)
            if (showSummary) {
                _done.value = DoneUi(
                    pushups = wake.pushups,
                    streak = Streaks.ui(wakes, today),
                    dayTotal = Stats.summary(wakes, today).today,
                )
            } else {
                _exit.value = true
            }
        }
    }

    /** Grava o registro; termina mesmo se a tela fechar no meio. */
    private suspend fun record(wake: Wake): List<Wake>? = withContext(NonCancellable) {
        runCatching { history.add(wake) }.getOrNull()
    }

    override fun onCleared() {
        recorder?.close()
        recorder = null
    }
}
