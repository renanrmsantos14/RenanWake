package br.renan.renanwake.ring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.PoseFrame
import br.renan.renanwake.pose.PushupCounter
import br.renan.renanwake.pose.PushupPhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado da tela de flexões. As chamadas de pose chegam na thread principal. */
class RingViewModel : ViewModel() {
    private val counter = PushupCounter(RingState.pushups)

    private val _counterState = MutableStateFlow(
        CounterState(reps = 0, target = RingState.pushups, phase = PushupPhase.CALIBRATING, done = false, hint = null),
    )
    val counterState: StateFlow<CounterState> = _counterState.asStateFlow()

    private val _pose = MutableStateFlow<PoseUi?>(null)
    val pose: StateFlow<PoseUi?> = _pose.asStateFlow()

    private val _cameraGranted = MutableStateFlow(false)
    val cameraGranted: StateFlow<Boolean> = _cameraGranted.asStateFlow()

    private val _cameraError = MutableStateFlow<String?>(null)
    val cameraError: StateFlow<String?> = _cameraError.asStateFlow()

    private val _emergencyAvailable = MutableStateFlow(false)
    val emergencyAvailable: StateFlow<Boolean> = _emergencyAvailable.asStateFlow()

    private val _emergencyOpen = MutableStateFlow(false)
    val emergencyOpen: StateFlow<Boolean> = _emergencyOpen.asStateFlow()

    private val _problem = MutableStateFlow(EmergencyProblem.random())
    val problem: StateFlow<EmergencyProblem> = _problem.asStateFlow()

    private val _answerWrong = MutableStateFlow(false)
    val answerWrong: StateFlow<Boolean> = _answerWrong.asStateFlow()

    private val _finished = MutableStateFlow(false)
    val finished: StateFlow<Boolean> = _finished.asStateFlow()

    init {
        viewModelScope.launch {
            while (!_finished.value) {
                if (!RingState.active) _finished.value = true
                if (RingState.elapsedMs() >= EMERGENCY_AFTER_MS) _emergencyAvailable.value = true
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
        if (_finished.value || _counterState.value.done) return
        _pose.value = PoseUi(frame, width, height)
        val state = counter.onFrame(frame)
        _counterState.value = state
        if (state.done) _finished.value = true
    }

    fun openEmergency() {
        _answerWrong.value = false
        _emergencyOpen.value = true
    }

    fun closeEmergency() {
        _emergencyOpen.value = false
    }

    fun submitAnswer(text: String) {
        if (text.trim().toIntOrNull() == _problem.value.answer) {
            _finished.value = true
        } else {
            _answerWrong.value = true
            _problem.value = EmergencyProblem.random()
        }
    }

    companion object {
        const val EMERGENCY_AFTER_MS = 3 * 60 * 1000L
    }
}
