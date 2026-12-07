package br.renan.renanwake.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.renan.renanwake.history.DayMark
import br.renan.renanwake.ui.theme.WakeColors

/** Segunda a domingo: dia com flexões fica laranja; hoje ganha um anel. */
@Composable
fun WeekRow(week: List<DayMark>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        week.forEach { day ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    day.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (day.today) WakeColors.OnBackground else WakeColors.Muted,
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(if (day.done) WakeColors.Orange else WakeColors.SurfaceHigh, CircleShape)
                        .then(
                            if (day.today && !day.done) Modifier.border(2.dp, WakeColors.Orange, CircleShape) else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (day.done) Box(Modifier.size(10.dp).background(Color.White, CircleShape))
                }
            }
        }
    }
}
