package br.renan.renanwake.ring

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.renan.renanwake.history.HistoryStore
import br.renan.renanwake.history.StreakUi
import br.renan.renanwake.history.Streaks
import br.renan.renanwake.history.Wake
import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PoseFrame
import br.renan.renanwake.pose.PushupCounter
import br.renan.renanwake.pose.PushupPhase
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
import java.time.LocalTime

/** Como o alarme terminou. */
enum class RingOutcome { PUSHUPS, EMERGENCY, STOPPED_ELSEWHERE }

/** Dados da tela "Concluído". */
data class DoneUi(val pushups: Int, val streak: StreakUi)

/** Estado da tela de flexões. As chamadas de pose chegam na thread principal. */
class RingViewModel(app: Application) : AndroidViewModel(app) {
    private val history = HistoryStore(app)
    private val target = RingState.pushups
    private val counter = PushupCounter(target)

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
            while (_outcome.value == null) {
                if (!RingState.active) _outcome.value = RingOutcome.STOPPED_ELSEWHERE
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
        if (_outcome.value != null) return
        _pose.value = PoseUi(frame, width, height)
        val state = counter.onFrame(frame)
        _counterState.value = state
        if (state.done) finishWithPushups()
    }

    private fun finishWithPushups() {
        _outcome.value = RingOutcome.PUSHUPS
        viewModelScope.launch {
            val today = LocalDate.now()
            // Se a gravação falhar, a tela Concluído aparece igual.
            val wakes = record(target) ?: listOf(Wake(today, "", target))
            _done.value = DoneUi(target, Streaks.ui(wakes, today))
        }
    }

    /** Grava o desligamento; termina mesmo se a tela fechar no meio. */
    private suspend fun record(pushups: Int): List<Wake>? = withContext(NonCancellable) {
        val time = LocalTime.now().let { "%02d:%02d".format(it.hour, it.minute) }
        runCatching { history.add(Wake(LocalDate.now(), time, pushups)) }.getOrNull()
    }

    fun openEmergency() {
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
        if (_solved.value < EMERGENCY_PROBLEMS) {
            _problem.value = EmergencyProblem.random()
            return
        }
        _emergencyOpen.value = false
        _outcome.value = RingOutcome.EMERGENCY
        // Registro com 0 flexões: é ele que zera a sequência.
        viewModelScope.launch { record(0) }
    }

    companion object {
        /** Contas certas seguidas que a Emergência exige. */
        const val EMERGENCY_PROBLEMS = 5
    }
}
