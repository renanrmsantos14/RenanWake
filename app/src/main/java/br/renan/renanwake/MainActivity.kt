package br.renan.renanwake

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import br.renan.renanwake.ui.AlarmsApp
import br.renan.renanwake.ui.theme.RenanWakeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RenanWakeTheme { AlarmsApp() }
        }
    }
}
