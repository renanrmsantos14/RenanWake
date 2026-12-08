package br.renan.renanwake.train

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import br.renan.renanwake.history.Streaks
import br.renan.renanwake.pose.BodySeen
import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.Point
import br.renan.renanwake.pose.PoseFrame
import br.renan.renanwake.pose.PushupPhase
import br.renan.renanwake.ring.DoneScreen
import br.renan.renanwake.ring.DoneUi
import br.renan.renanwake.ring.PoseUi
import br.renan.renanwake.ring.RingScreen
import br.renan.renanwake.ui.theme.RenanWakeTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Prints do treino livre (sem meta, com "Terminar"), gerados no CI na mesma pasta dos outros. Só dados fictícios. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h760dp-xhdpi")
class TrainScreenshotTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val thursday = monday.plusDays(3)
    private val fourDays = (0L..3L).map { monday.plusDays(it) }.toSet()

    private fun shot(name: String, content: @Composable () -> Unit) {
        captureRoboImage("build/prints/$name.png") { RenanWakeTheme { content() } }
    }

    // Corpo visto de frente, celular no chão: imagem de 480 x 640.
    private fun pose(elbowOut: Float, drop: Float) = PoseUi(
        PoseFrame(
            timestampMs = 0,
            nose = Point(240f, 190f + drop, 0.9f),
            leftShoulder = Point(165f, 270f + drop, 0.9f),
            rightShoulder = Point(315f, 270f + drop, 0.9f),
            leftElbow = Point(150f - elbowOut, 365f + drop / 2, 0.9f),
            rightElbow = Point(330f + elbowOut, 365f + drop / 2, 0.9f),
            leftWrist = Point(160f, 460f, 0.9f),
            rightWrist = Point(320f, 460f, 0.9f),
        ),
        width = 480,
        height = 640,
    )

    private fun state(
        reps: Int,
        phase: PushupPhase,
        depth: Float = 0f,
        elbowDeg: Float? = null,
        calibration: Float = 1f,
    ) = CounterState(
        reps = reps, target = TRAIN_TARGET, phase = phase, done = false, hint = null, depth = depth,
        elbowDeg = elbowDeg, seen = BodySeen(shoulders = true, elbows = true, wrists = true), calibration = calibration,
    )

    private fun train(name: String, counter: CounterState, pose: PoseUi?) = shot(name) {
        RingScreen(
            counter = counter,
            pose = pose,
            cameraGranted = true,
            cameraError = null,
            onRequestCamera = {},
            onOpenEmergency = {},
            emergencyEnabled = false,
            onFinish = {},
            camera = { modifier ->
                Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF3A4A52), Color(0xFF1B262B)))))
            },
        )
    }

    @Test
    fun treino() = train("treino", state(7, PushupPhase.UP, depth = 0.55f, elbowDeg = 128f), pose(elbowOut = 45f, drop = 70f))

    @Test
    fun treinoCalibrando() = train(
        "treino-calibrando",
        state(0, PushupPhase.CALIBRATING, elbowDeg = 171f, calibration = 0.6f),
        pose(elbowOut = 0f, drop = 0f),
    )

    @Test
    fun treinoConcluido() = shot("treino-concluido") {
        DoneScreen(
            done = DoneUi(pushups = 12, streak = Streaks.ui(fourDays, thursday), dayTotal = 34),
            onContinue = {},
        )
    }
}
