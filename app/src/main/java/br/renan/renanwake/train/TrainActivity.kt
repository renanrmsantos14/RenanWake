package br.renan.renanwake.train

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import br.renan.renanwake.ring.CameraPreview
import br.renan.renanwake.ring.Coach
import br.renan.renanwake.ring.DoneScreen
import br.renan.renanwake.ring.PoseAnalyzer
import br.renan.renanwake.ring.RingScreen
import br.renan.renanwake.ring.RingState
import br.renan.renanwake.ui.theme.RenanWakeTheme

/**
 * Treino livre: a mesma câmera, comandos, bipes e voz do alarme, mas sem alarme tocando e sem meta.
 * "Terminar" ou Voltar gravam as flexões (se houve) e mostram o resumo do dia.
 */
class TrainActivity : ComponentActivity() {
    private val vm: TrainViewModel by viewModels()
    private val analyzer = PoseAnalyzer { frame, w, h -> vm.onPose(frame, w, h) }

    private val cameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { vm.setCameraGranted(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Alarme tocando: a câmera é dele.
        if (RingState.active) {
            finish()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (hasCameraPermission()) vm.setCameraGranted(true) else cameraPermission.launch(Manifest.permission.CAMERA)
        setContent {
            // No resumo (ou com a gravação em curso) Voltar fecha; antes disso, termina o treino.
            BackHandler { if (vm.ended.value) finish() else vm.finish() }
            val counter by vm.counterState.collectAsStateWithLifecycle()
            val pose by vm.pose.collectAsStateWithLifecycle()
            val cameraGranted by vm.cameraGranted.collectAsStateWithLifecycle()
            val cameraError by vm.cameraError.collectAsStateWithLifecycle()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val ended by vm.ended.collectAsStateWithLifecycle()
            val done by vm.done.collectAsStateWithLifecycle()
            val exit by vm.exit.collectAsStateWithLifecycle()
            // Bipe e voz: criados com a tela e liberados ao sair dela.
            val coach = remember { Coach(applicationContext) }
            DisposableEffect(coach) { onDispose { coach.release() } }
            LaunchedEffect(settings.beep, settings.voice) { coach.configure(settings.beep, settings.voice) }
            LaunchedEffect(counter) { if (!ended) coach.onState(counter) }
            LaunchedEffect(exit) { if (exit) finish() }
            LaunchedEffect(done) {
                // No resumo a tela pode apagar sozinha.
                if (done != null) window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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
                            onOpenEmergency = {},
                            emergencyEnabled = false,
                            onFinish = { vm.finish() },
                            camera = { modifier ->
                                // Depois de "Terminar" a câmera sai, mesmo antes do resumo carregar.
                                if (!ended) {
                                    CameraPreview(analyzer = analyzer, onError = vm::onCameraError, modifier = modifier)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    private fun hasCameraPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    override fun onStop() {
        // Saiu do resumo: ele não precisa esperar o toque em Continuar.
        if (vm.done.value != null) {
            finish()
        } else if (!isChangingConfigurations) {
            // Saiu do app no meio do treino: grava o que já contou, para não perder se o processo morrer.
            vm.finish(showSummary = false)
        }
        super.onStop()
    }

    override fun onDestroy() {
        analyzer.close()
        super.onDestroy()
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, TrainActivity::class.java)
    }
}
