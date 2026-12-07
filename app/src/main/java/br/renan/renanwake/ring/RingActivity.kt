package br.renan.renanwake.ring

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.renan.renanwake.ui.theme.RenanWakeTheme

/** Tela cheia sobre o bloqueio: câmera frontal, contador, esqueleto e Emergência após 3 min. */
class RingActivity : ComponentActivity() {
    private val vm: RingViewModel by viewModels()
    private val analyzer = PoseAnalyzer { frame, w, h -> vm.onPose(frame, w, h) }

    private val cameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { vm.setCameraGranted(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!RingState.active && vm.outcome.value == null) {
            finish()
            return
        }
        showOverLockScreen()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (hasCameraPermission()) vm.setCameraGranted(true) else cameraPermission.launch(Manifest.permission.CAMERA)
        setContent {
            // Voltar não desliga: só as flexões ou a Emergência desligam.
            BackHandler {}
            val counter by vm.counterState.collectAsStateWithLifecycle()
            val pose by vm.pose.collectAsStateWithLifecycle()
            val cameraGranted by vm.cameraGranted.collectAsStateWithLifecycle()
            val cameraError by vm.cameraError.collectAsStateWithLifecycle()
            val emergencyOpen by vm.emergencyOpen.collectAsStateWithLifecycle()
            val problem by vm.problem.collectAsStateWithLifecycle()
            val answerWrong by vm.answerWrong.collectAsStateWithLifecycle()
            val solved by vm.solved.collectAsStateWithLifecycle()
            val streakDays by vm.streakDays.collectAsStateWithLifecycle()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val outcome by vm.outcome.collectAsStateWithLifecycle()
            val done by vm.done.collectAsStateWithLifecycle()
            // Bipe e voz: criados com a tela e liberados ao sair dela.
            val coach = remember { Coach(applicationContext) }
            DisposableEffect(coach) { onDispose { coach.release() } }
            LaunchedEffect(settings.beep, settings.voice) { coach.configure(settings.beep, settings.voice) }
            LaunchedEffect(counter) { coach.onState(counter) }
            LaunchedEffect(outcome) {
                when (outcome) {
                    null -> Unit
                    RingOutcome.PUSHUPS -> {
                        // O som para já; a tela fica para mostrar a sequência e pode apagar sozinha.
                        AlarmService.stop(applicationContext)
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    RingOutcome.EMERGENCY -> {
                        AlarmService.stop(applicationContext)
                        finish()
                    }
                    RingOutcome.STOPPED_ELSEWHERE -> finish()
                }
            }
            RenanWakeTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val doneUi = done
                    if (doneUi != null) {
                        DoneScreen(done = doneUi, onContinue = ::finish)
                    } else {
                        RingScreen(
                            counter = counter,
                            pose = pose,
                            cameraGranted = cameraGranted,
                            cameraError = cameraError,
                            onRequestCamera = { cameraPermission.launch(Manifest.permission.CAMERA) },
                            onOpenEmergency = vm::openEmergency,
                            // Sem câmera não há como fazer flexões: a Emergência aparece mesmo desligada.
                            emergencyEnabled = settings.emergencyEnabled || !cameraGranted || cameraError != null,
                            camera = { modifier ->
                                // Com o alarme já desligado a câmera sai, mesmo antes de a sequência carregar.
                                if (outcome == null) {
                                    CameraPreview(analyzer = analyzer, onError = vm::onCameraError, modifier = modifier)
                                }
                            },
                        )
                        if (emergencyOpen) {
                            EmergencyDialog(
                                problem = problem,
                                wrong = answerWrong,
                                solved = solved,
                                total = settings.emergencyProblems,
                                streakDays = streakDays,
                                onSubmit = vm::submitAnswer,
                                onDismiss = vm::closeEmergency,
                            )
                        }
                    }
                }
            }
        }
    }

    // Outro alarme tocou com a tela "Concluído" ainda aberta: recomeça do zero, com contador novo.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (vm.outcome.value != null && RingState.active) {
            finish()
            startActivity(intent)
        }
    }

    private fun hasCameraPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        RingState.shown(this)
    }

    override fun onStop() {
        RingState.hidden(this)
        // Saiu da tela "Concluído": ela não precisa esperar o toque em Continuar.
        if (vm.outcome.value != null) finish()
        super.onStop()
    }

    override fun onDestroy() {
        analyzer.close()
        super.onDestroy()
    }
}
