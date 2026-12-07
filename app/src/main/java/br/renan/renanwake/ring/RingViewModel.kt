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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    /** Segundos até a Emergência liberar; 0 = liberada. */
    private val _emergencyInSeconds = MutableStateFlow(secondsToEmergency())
    val emergencyInSeconds: StateFlow<Int> = _emergencyInSeconds.asStateFlow()

    private val _emergencyOpen = MutableStateFlow(false)
    val emergencyOpen: StateFlow<Boolean> = _emergencyOpen.asStateFlow()

    private val _problem = MutableStateFlow(EmergencyProblem.random())
    val problem: StateFlow<EmergencyProblem> = _problem.asStateFlow()

    private val _answerWrong = MutableStateFlow(false)
    val answerWrong: StateFlow<Boolean> = _answerWrong.asStateFlow()

    private val _outcome = MutableStateFlow<RingOutcome?>(null)
    val outcome: StateFlow<RingOutcome?> = _outcome.asStateFlow()

    private val _done = MutableStateFlow<DoneUi?>(null)
    val done: StateFlow<DoneUi?> = _done.asStateFlow()

    init {
        viewModelScope.launch {
            while (_outcome.value == null) {
                if (!RingState.active) _outcome.value = RingOutcome.STOPPED_ELSEWHERE
                _emergencyInSeconds.value = secondsToEmergency()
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
            val time = LocalTime.now().let { "%02d:%02d".format(it.hour, it.minute) }
            // A gravação termina mesmo se a tela fechar no meio; se falhar, a tela Concluído aparece igual.
            val days = withContext(NonCancellable) {
                runCatching { history.add(Wake(today, time, target)) }.getOrNull()
            }?.map { it.date }?.toSet() ?: setOf(today)
            _done.value = DoneUi(target, Streaks.ui(days, today))
        }
    }

    fun openEmergency() {
        if (_emergencyInSeconds.value > 0) return
        _answerWrong.value = false
        _emergencyOpen.value = true
    }

    fun closeEmergency() {
        _emergencyOpen.value = false
    }

    fun submitAnswer(text: String) {
        if (text.trim().toIntOrNull() == _problem.value.answer) {
            _emergencyOpen.value = false
            _outcome.value = RingOutcome.EMERGENCY
        } else {
            _answerWrong.value = true
            _problem.value = EmergencyProblem.random()
        }
    }

    private fun secondsToEmergency(): Int =
        ((EMERGENCY_AFTER_MS - RingState.elapsedMs()).coerceAtLeast(0L) / 1000L).toInt()

    companion object {
        const val EMERGENCY_AFTER_MS = 3 * 60 * 1000L
    }
}
