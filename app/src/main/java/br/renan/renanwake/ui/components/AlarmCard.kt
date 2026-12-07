package br.renan.renanwake.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.alarm.daysText
import br.renan.renanwake.alarm.timeText
import br.renan.renanwake.ui.theme.Spacing
import br.renan.renanwake.ui.theme.WakeColors

@Composable
fun AlarmCard(
    alarm: Alarm,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    WakeCard(modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    alarm.timeText(),
                    style = MaterialTheme.typography.displayMedium,
                    color = if (alarm.enabled) WakeColors.OnBackground else WakeColors.Faint,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    Text(alarm.daysText(), style = MaterialTheme.typography.bodyMedium, color = WakeColors.Muted)
                    Text(
                        "${alarm.pushups} flexões",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (alarm.enabled) WakeColors.Blue else WakeColors.Faint,
                    )
                }
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = WakeColors.Green,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = WakeColors.SurfaceHigh,
                    uncheckedBorderColor = WakeColors.Outline,
                    uncheckedThumbColor = WakeColors.Muted,
                ),
            )
        }
    }
}
