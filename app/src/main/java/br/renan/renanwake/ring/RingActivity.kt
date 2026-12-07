package br.renan.renanwake.ring

import android.Manifest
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
        if (!RingState.active) {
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
            val emergencyAvailable by vm.emergencyAvailable.collectAsStateWithLifecycle()
            val emergencyOpen by vm.emergencyOpen.collectAsStateWithLifecycle()
            val problem by vm.problem.collectAsStateWithLifecycle()
            val answerWrong by vm.answerWrong.collectAsStateWithLifecycle()
            val finished by vm.finished.collectAsStateWithLifecycle()

            LaunchedEffect(finished) {
                if (finished) {
                    AlarmService.stop(applicationContext)
                    finish()
                }
            }

            RenanWakeTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    RingScreen(
                        counter = counter,
                        pose = pose,
                        cameraGranted = cameraGranted,
                        cameraError = cameraError,
                        emergencyAvailable = emergencyAvailable,
                        onRequestCamera = { cameraPermission.launch(Manifest.permission.CAMERA) },
                        onOpenEmergency = vm::openEmergency,
                        camera = { modifier ->
                            CameraPreview(analyzer = analyzer, onError = vm::onCameraError, modifier = modifier)
                        },
                    )
                    if (emergencyOpen) {
                        EmergencyDialog(
                            problem = problem,
                            wrong = answerWrong,
                            onSubmit = vm::submitAnswer,
                            onDismiss = vm::closeEmergency,
                        )
                    }
                }
            }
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
        RingState.visible = true
    }

    override fun onStop() {
        RingState.visible = false
        super.onStop()
    }

    override fun onDestroy() {
        analyzer.close()
        super.onDestroy()
    }
}
