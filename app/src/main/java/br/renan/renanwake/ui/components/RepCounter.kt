package br.renan.renanwake.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Contador grande "3 / 10". */
@Composable
fun RepCounter(reps: Int, target: Int, modifier: Modifier = Modifier) {
    Text(
        text = "$reps / $target",
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}
