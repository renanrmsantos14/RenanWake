package br.renan.renanwake.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.history.Source
import br.renan.renanwake.history.Stats
import br.renan.renanwake.history.StreakUi
import br.renan.renanwake.history.Streaks
import br.renan.renanwake.history.Wake
import br.renan.renanwake.ui.components.DeleteWakeCard
import br.renan.renanwake.ui.components.LogPushupsCard
import br.renan.renanwake.ui.components.MainTab
import br.renan.renanwake.permissions.PermissionStatus
import br.renan.renanwake.pose.BodySeen
import br.renan.renanwake.pose.CounterState
import br.renan.renanwake.pose.Point
import br.renan.renanwake.pose.PoseFrame
import br.renan.renanwake.pose.PushupCounter
import br.renan.renanwake.pose.PushupPhase
import br.renan.renanwake.pose.RepEvent
import br.renan.renanwake.ring.DoneScreen
import br.renan.renanwake.ring.DoneUi
import br.renan.renanwake.ring.EmergencyCard
import br.renan.renanwake.ring.EmergencyProblem
import br.renan.renanwake.update.UpdateUi
import br.renan.renanwake.ring.PoseUi
import br.renan.renanwake.ring.RingScreen
import br.renan.renanwake.ui.theme.RenanWakeTheme
import br.renan.renanwake.ui.theme.WakeColors
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Prints das telas, gerados no CI (Roborazzi + Robolectric, sem emulador) em `app/build/prints`.
 * Só dados fictícios. A câmera é um fundo falso com um esqueleto sintético.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h760dp-xhdpi")
class ScreenshotTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val thursday = monday.plusDays(3)
    private val fourDays = (0L..3L).map { monday.plusDays(it) }.toSet()
    private val allGranted = PermissionStatus(camera = true, notifications = true, exactAlarms = true, fullScreen = true)

    private fun shot(name: String, content: @Composable () -> Unit) {
        captureRoboImage("build/prints/$name.png") { RenanWakeTheme { content() } }
    }

    /** Casca das abas com cabeçalho, versão e barra inferior, como o app a monta. */
    private fun tabbed(name: String, tab: MainTab, streak: StreakUi, content: @Composable () -> Unit) = shot(name) {
        MainScaffold(tab = tab, onTab = {}, streak = streak, onOpenSettings = {}, content = content)
    }

    private fun alarmesContent(
        alarms: List<Alarm>,
        permissions: PermissionStatus,
        update: UpdateUi? = null,
    ): @Composable () -> Unit = {
        AlarmListScreen(
            alarms = alarms,
            permissions = permissions,
            update = update, onUpdate = {},
            onAdd = {}, onOpen = {}, onToggle = { _, _ -> },
            onRequestCamera = {}, onRequestNotifications = {}, onOpenExactAlarms = {}, onOpenFullScreen = {},
        )
    }

    private val twoAlarms = listOf(
        Alarm(id = 1, hour = 6, minute = 30, days = setOf(1, 2, 3, 4, 5), pushups = 10),
        Alarm(id = 2, hour = 9, minute = 0, days = setOf(6, 7), enabled = false, pushups = 20),
    )

    @Test
    fun lista() = tabbed("lista", MainTab.ALARMES, Streaks.ui(fourDays, thursday), alarmesContent(twoAlarms, allGranted))

    @Test
    fun alarmes() = tabbed("alarmes", MainTab.ALARMES, Streaks.ui(fourDays, thursday), alarmesContent(twoAlarms, allGranted))

    @Test
    fun listaAtualizacao() = tabbed(
        "lista-atualizacao", MainTab.ALARMES, Streaks.ui(fourDays, thursday),
        alarmesContent(twoAlarms.take(1), allGranted, UpdateUi.Available("0.0.99")),
    )

    @Test
    fun listaPrimeiroUso() = tabbed(
        "lista-primeiro-uso", MainTab.ALARMES, Streaks.ui(emptySet(), thursday),
        alarmesContent(emptyList(), allGranted.copy(camera = false, fullScreen = false)),
    )

    private val todayWakes = listOf(
        Wake(thursday, "06:31", 10, Source.ALARM),
        Wake(thursday, "12:10", 8, Source.TRAINING),
        Wake(thursday, "18:45", 5, Source.MANUAL),
    )

    private fun hojeShot(name: String, wakes: List<Wake>, goal: Int = 30, tab: MainTab = MainTab.HOJE) {
        val streak = Streaks.ui(wakes, thursday)
        tabbed(name, tab, streak) {
            HomeScreen(
                stats = Stats.summary(wakes, thursday),
                dailyGoal = goal,
                streak = streak,
                todayWakes = Stats.todayWakes(wakes, thursday),
                update = null, onUpdate = {},
                onTrain = {}, onLog = {},
            )
        }
    }

    @Test
    fun hoje() = hojeShot("hoje", todayWakes)

    @Test
    fun hojeVazio() = hojeShot("hoje-vazio", emptyList())

    @Test
    fun hojeMetaBatida() = hojeShot(
        "hoje-meta-batida",
        todayWakes + Wake(thursday, "20:00", 12, Source.TRAINING),
    )

    @Test
    fun registrar() = shot("registrar") {
        val streak = Streaks.ui(todayWakes, thursday)
        Box(Modifier.fillMaxSize()) {
            MainScaffold(tab = MainTab.HOJE, onTab = {}, streak = streak, onOpenSettings = {}) {
                HomeScreen(
                    stats = Stats.summary(todayWakes, thursday),
                    dailyGoal = 30,
                    streak = streak,
                    todayWakes = Stats.todayWakes(todayWakes, thursday),
                    update = null, onUpdate = {},
                    onTrain = {}, onLog = {},
                )
            }
            Box(
                Modifier.fillMaxSize().background(Color(0xCC000000)).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                LogPushupsCard(onConfirm = {}, onCancel = {})
            }
        }
    }

    // Duas semanas até quinta 10/12/2026 (hoje), com as três origens, uma Emergência e um dia em branco.
    private val progressWakes = buildList {
        val plan = listOf(
            -13 to listOf(Wake(thursday.minusDays(13), "06:30", 10, Source.ALARM)),
            -12 to listOf(Wake(thursday.minusDays(12), "06:31", 10, Source.ALARM), Wake(thursday.minusDays(12), "19:05", 12, Source.TRAINING)),
            -11 to listOf(Wake(thursday.minusDays(11), "06:30", 10, Source.ALARM)),
            -9 to listOf(Wake(thursday.minusDays(9), "07:02", 0, Source.ALARM)),
            -8 to listOf(Wake(thursday.minusDays(8), "06:30", 15, Source.ALARM), Wake(thursday.minusDays(8), "18:20", 20, Source.MANUAL)),
            -7 to listOf(Wake(thursday.minusDays(7), "06:30", 10, Source.ALARM), Wake(thursday.minusDays(7), "12:40", 25, Source.TRAINING)),
            -6 to listOf(Wake(thursday.minusDays(6), "06:32", 10, Source.ALARM)),
            -5 to listOf(Wake(thursday.minusDays(5), "06:30", 10, Source.ALARM), Wake(thursday.minusDays(5), "21:00", 30, Source.MANUAL)),
            -4 to listOf(Wake(thursday.minusDays(4), "06:30", 10, Source.ALARM), Wake(thursday.minusDays(4), "13:15", 18, Source.TRAINING)),
            -3 to listOf(Wake(thursday.minusDays(3), "06:29", 10, Source.ALARM)),
            -2 to listOf(Wake(thursday.minusDays(2), "06:30", 10, Source.ALARM), Wake(thursday.minusDays(2), "17:50", 22, Source.TRAINING)),
            -1 to listOf(Wake(thursday.minusDays(1), "06:31", 10, Source.ALARM), Wake(thursday.minusDays(1), "20:10", 16, Source.MANUAL)),
            0 to todayWakes,
        )
        plan.forEach { addAll(it.second) }
    }

    private fun progressoShot(name: String, wakes: List<Wake>, days: Int = 7) {
        val streak = Streaks.ui(wakes, thursday)
        tabbed(name, MainTab.PROGRESSO, streak) {
            ProgressScreen(
                stats = Stats.summary(wakes, thursday),
                wakes = wakes,
                today = thursday,
                onDelete = {},
                initialDays = days,
            )
        }
    }

    @Test
    fun progresso() = progressoShot("progresso", progressWakes)

    @Test
    fun progresso30Dias() = progressoShot("progresso-30-dias", progressWakes, days = 30)

    @Test
    fun progressoVazio() = progressoShot("progresso-vazio", emptyList())

    @Test
    fun excluir() = shot("excluir") {
        val streak = Streaks.ui(progressWakes, thursday)
        Box(Modifier.fillMaxSize()) {
            MainScaffold(tab = MainTab.PROGRESSO, onTab = {}, streak = streak, onOpenSettings = {}) {
                ProgressScreen(
                    stats = Stats.summary(progressWakes, thursday),
                    wakes = progressWakes,
                    today = thursday,
                    onDelete = {},
                )
            }
            Box(
                Modifier.fillMaxSize().background(Color(0xCC000000)).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                DeleteWakeCard(wake = todayWakes.last(), onConfirm = {}, onCancel = {})
            }
        }
    }

    @Test
    fun edicao() = shot("edicao") {
        AlarmEditScreen(
            editor = Editor(Alarm(id = 1, hour = 6, minute = 30, days = setOf(1, 2, 3, 4, 5), pushups = 10), isNew = false),
            soundTitle = "Alarme padrão do sistema",
            onChange = {}, onPickSound = {}, onSave = {}, onDelete = {}, onClose = {},
        )
    }

    // Corpo visto de frente, celular no chão: imagem de 480 x 640.
    private fun pose(elbowOut: Float, drop: Float, hands: Boolean = true) = PoseUi(
        PoseFrame(
            timestampMs = 0,
            nose = Point(240f, 190f + drop, 0.9f),
            leftShoulder = Point(165f, 270f + drop, 0.9f),
            rightShoulder = Point(315f, 270f + drop, 0.9f),
            leftElbow = Point(150f - elbowOut, 365f + drop / 2, 0.9f),
            rightElbow = Point(330f + elbowOut, 365f + drop / 2, 0.9f),
            leftWrist = if (hands) Point(160f, 460f, 0.9f) else null,
            rightWrist = if (hands) Point(320f, 460f, 0.9f) else null,
        ),
        width = 480,
        height = 640,
    )

    private fun state(
        reps: Int,
        phase: PushupPhase,
        hint: String?,
        depth: Float = 0f,
        elbowDeg: Float? = null,
        seen: BodySeen = BodySeen(shoulders = true, elbows = true, wrists = true),
        calibration: Float = 1f,
        event: RepEvent? = null,
    ) = CounterState(
        reps = reps, target = 10, phase = phase, done = false, hint = hint, depth = depth, elbowDeg = elbowDeg,
        seen = seen, calibration = calibration, event = event, eventSeq = if (event == null) 0 else 1,
    )

    private fun ring(name: String, counter: CounterState, pose: PoseUi?) = shot(name) {
        RingScreen(
            counter = counter,
            pose = pose,
            cameraGranted = true,
            cameraError = null,
            onRequestCamera = {},
            onOpenEmergency = {},
            emergencyEnabled = true,
            camera = { modifier ->
                Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF3A4A52), Color(0xFF1B262B)))))
            },
        )
    }

    @Test
    fun flexoesCalibrando() = ring(
        "flexoes-1-calibrando",
        state(0, PushupPhase.CALIBRATING, PushupCounter.HINT_STRAIGHTEN, elbowDeg = 171f, calibration = 0.6f),
        pose(elbowOut = 0f, drop = 0f),
    )

    @Test
    fun flexoesDescendo() = ring(
        "flexoes-2-descendo",
        state(3, PushupPhase.UP, PushupCounter.HINT_GO_DOWN, depth = 0.55f, elbowDeg = 128f),
        pose(elbowOut = 45f, drop = 70f),
    )

    @Test
    fun flexoesContou() = ring(
        "flexoes-3-contou",
        state(4, PushupPhase.UP, PushupCounter.HINT_GO_DOWN, depth = 0.05f, elbowDeg = 168f, event = RepEvent.COUNTED),
        pose(elbowOut = 0f, drop = 0f),
    )

    @Test
    fun flexoesNaoContou() = ring(
        "flexoes-4-nao-contou",
        state(4, PushupPhase.UP, PushupCounter.HINT_GO_DOWN, depth = 0.1f, elbowDeg = 160f, event = RepEvent.SHALLOW),
        pose(elbowOut = 10f, drop = 10f),
    )

    @Test
    fun flexoesSubaAgora() = ring(
        "flexoes-6-suba-agora",
        state(4, PushupPhase.DOWN, null, depth = 1f, elbowDeg = 84f),
        pose(elbowOut = 55f, drop = 95f),
    )

    @Test
    fun flexoesSemMaos() = ring(
        "flexoes-5-sem-maos",
        state(
            4, PushupPhase.NO_BODY, PushupCounter.HINT_NO_HANDS,
            seen = BodySeen(shoulders = true, elbows = true, wrists = false),
        ),
        pose(elbowOut = 0f, drop = 0f, hands = false),
    )

    @Test
    fun emergencia() = shot("emergencia") {
        Box(
            Modifier.fillMaxSize().background(WakeColors.BackgroundDeep).padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            EmergencyCard(
                problem = EmergencyProblem(17, 6, 28), wrong = false, solved = 2, total = 5, streakDays = 4,
                onSubmit = {}, onDismiss = {},
            )
        }
    }

    @Test
    fun concluido() = shot("concluido") {
        DoneScreen(done = DoneUi(pushups = 10, streak = Streaks.ui(fourDays, thursday)), onContinue = {})
    }
}
