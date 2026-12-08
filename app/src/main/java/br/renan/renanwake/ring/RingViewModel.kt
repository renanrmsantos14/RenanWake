package br.renan.renanwake.ring

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.renan.renanwake.BuildConfig
import br.renan.renanwake.diagnostics.DiagnosticCsv
import br.renan.renanwake.diagnostics.DiagnosticRecorder
import br.renan.renanwake.diagnostics.DiagnosticStore
import br.renan.renanwake.history.HistoryStore
import br.renan.renanwake.history.Source
import br.renan.renanwake.history.StreakUi
import br.renan.renanwake.history.Streaks
import br.renan.renanwake.history.Wake
import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PoseFrame
import br.renan.renanwake.pose.PushupCounter
import br.renan.renanwake.pose.PushupPhase
import br.renan.renanwake.settings.Settings
import br.renan.renanwake.settings.SettingsStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Como o alarme terminou. */
enum class RingOutcome { PUSHUPS, EMERGENCY, STOPPED_ELSEWHERE }

/** Dados da tela "Concluído". */
data class DoneUi(val pushups: Int, val streak: StreakUi)

/** Estado da tela de flexões. As chamadas de pose chegam na thread principal. */
class RingViewModel(app: Application) : AndroidViewModel(app) {
    private val history = HistoryStore(app)
    private val target = RingState.pushups

    /** Nulo até as configurações carregarem; quadros de pose que chegam antes são ignorados. */
    private var counter: PushupCounter? = null
    private var recorder: DiagnosticRecorder? = null

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _counterState = MutableStateFlow(
        CounterState(reps = 0, target = target, phase = PushupPhase.CALIBRATING, done = false, hint = null),
    )
    val counterState: StateFlow<CounterState> = _counterState.asStateFlow()

    private val _pose = MutableStateFlow<PoseUi?>(null)
    val pose: StateFlow<PoseUi?> = _pose.asStateFlow()

    private val _cameraGranted = MutableStateFlow(false)
    val cameraGranted: StateFlow<Boolean> = _cameraGranted.asStateFlow()

    private val _cameraError = MutableStateFlow<String?>(null)
    val cameraError: StateFlow<String?> = _cameraError.asStateFlow()

    private val _emergencyOpen = MutableStateFlow(false)
    val emergencyOpen: StateFlow<Boolean> = _emergencyOpen.asStateFlow()

    private val _problem = MutableStateFlow(EmergencyProblem.random())
    val problem: StateFlow<EmergencyProblem> = _problem.asStateFlow()

    private val _answerWrong = MutableStateFlow(false)
    val answerWrong: StateFlow<Boolean> = _answerWrong.asStateFlow()

    /** Contas certas em sequência na Emergência; um erro volta a zero. */
    private val _solved = MutableStateFlow(0)
    val solved: StateFlow<Int> = _solved.asStateFlow()

    /** Sequência que a Emergência vai zerar, para o aviso do diálogo. */
    val streakDays: StateFlow<Int> = history.wakes
        .map { Streaks.ui(it, LocalDate.now()).days }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _outcome = MutableStateFlow<RingOutcome?>(null)
    val outcome: StateFlow<RingOutcome?> = _outcome.asStateFlow()

    private val _done = MutableStateFlow<DoneUi?>(null)
    val done: StateFlow<DoneUi?> = _done.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = runCatching { SettingsStore(app).current() }.getOrDefault(Settings())
            _settings.value = loaded
            if (loaded.diagnostics && _outcome.value == null) recorder = createRecorder(app, loaded)
            counter = PushupCounter(target, loaded.rigor.counterConfig())
        }
        viewModelScope.launch {
            while (_outcome.value == null) {
                if (!RingState.active) finish(RingOutcome.STOPPED_ELSEWHERE)
                delay(1000)
            }
        }
    }

    /** Arquivo de diagnóstico deste alarme; nulo se não der para criar (o alarme segue igual). */
    private fun createRecorder(app: Application, settings: Settings): DiagnosticRecorder? = runCatching {
        val now = LocalDateTime.now()
        val file = DiagnosticStore(app).newFile(now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")))
        val header = DiagnosticCsv.header(
            BuildConfig.VERSION_NAME, settings.rigor.name, target,
            ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        )
        DiagnosticRecorder(file, header)
    }.getOrNull()

    /** Fixa o desfecho e fecha o arquivo de diagnóstico, qualquer que seja ele. */
    private fun finish(outcome: RingOutcome) {
        _outcome.value = outcome
        recorder?.close()
        recorder = null
    }

    override fun onCleared() {
        recorder?.close()
        recorder = null
    }

    fun setCameraGranted(granted: Boolean) {
        _cameraGranted.value = granted
    }

    fun onCameraError(message: String) {
        _cameraError.value = message
    }

    fun onPose(frame: PoseFrame, width: Int, height: Int) {
        if (_outcome.value != null) return
        val counter = counter ?: return
        _pose.value = PoseUi(frame, width, height)
        val state = counter.onFrame(frame)
        _counterState.value = state
        recorder?.record(frame, state)
        if (state.done) finishWithPushups()
    }

    private fun finishWithPushups() {
        finish(RingOutcome.PUSHUPS)
        viewModelScope.launch {
            val today = LocalDate.now()
            // Se a gravação falhar, a tela Concluído aparece igual.
            val wakes = record(target) ?: listOf(Wake(today, "", target, Source.ALARM))
            _done.value = DoneUi(target, Streaks.ui(wakes, today))
        }
    }

    /** Grava o desligamento; termina mesmo se a tela fechar no meio. */
    private suspend fun record(pushups: Int): List<Wake>? = withContext(NonCancellable) {
        val time = LocalTime.now().let { "%02d:%02d".format(it.hour, it.minute) }
        runCatching { history.add(Wake(LocalDate.now(), time, pushups, Source.ALARM)) }.getOrNull()
    }

    fun openEmergency() {
        // Desligada só vale com a câmera funcionando; sem ela o alarme ficaria sem saída.
        val cameraWorks = _cameraGranted.value && _cameraError.value == null
        if (!_settings.value.emergencyEnabled && cameraWorks) return
        _answerWrong.value = false
        _solved.value = 0
        _emergencyOpen.value = true
    }

    fun closeEmergency() {
        _emergencyOpen.value = false
    }

    fun submitAnswer(text: String) {
        if (_outcome.value != null) return
        val right = text.trim().toIntOrNull() == _problem.value.answer
        _answerWrong.value = !right
        _solved.value = if (right) _solved.value + 1 else 0
        if (_solved.value < _settings.value.emergencyProblems) {
            _problem.value = EmergencyProblem.random()
            return
        }
        _emergencyOpen.value = false
        finish(RingOutcome.EMERGENCY)
        // Registro com 0 flexões: é ele que zera a sequência.
        viewModelScope.launch { record(0) }
    }
}
