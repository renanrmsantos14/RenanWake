package br.renan.renanwake.ui

import androidx.compose.runtime.Composable
import br.renan.renanwake.pose.Rigor
import br.renan.renanwake.settings.Settings
import br.renan.renanwake.ui.theme.RenanWakeTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Prints da tela de Configurações, gerados no CI em `app/build/prints`. Só dados fictícios. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h1500dp-xhdpi")
class SettingsScreenshotTest {
    private fun shot(name: String, content: @Composable () -> Unit) {
        captureRoboImage("build/prints/$name.png") { RenanWakeTheme { content() } }
    }

    private fun screen(settings: Settings, count: Int, message: String? = null): @Composable () -> Unit = {
        SettingsScreen(
            settings = settings,
            diagnosticsCount = count,
            updateMessage = message,
            onChange = {},
            onShareDiagnostics = {},
            onClearDiagnostics = {},
            onExportBackup = {},
            onImportBackup = {},
            onCheckUpdate = {},
            onBack = {},
        )
    }

    @Test
    fun configuracoes() = shot("configuracoes", screen(Settings(), count = 0))

    @Test
    fun configuracoesDiagnostico() = shot(
        "configuracoes-diagnostico",
        screen(Settings(diagnostics = true, rigor = Rigor.EASY), count = 3, message = "Você está na versão mais recente"),
    )
}
