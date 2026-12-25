package com.example.lifeos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.WeeklyDensity
import com.example.lifeos.domain.WeeklyDensityCalculator
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WeeklyDensityRow(
    tasks: List<Task>,
    modifier: Modifier = Modifier,
    anchorDate: LocalDate = LocalDate.now(),
) {
    val density: WeeklyDensity = remember(tasks, anchorDate) {
        WeeklyDensityCalculator.forWeek(tasks, anchorDate)
    }
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surfaceContainerHighest

    AppSurface(modifier = modifier, contentPadding = 16.dp) {
        Text(
            text = stringResource(R.string.weekly_density_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(stringResource(R.string.weekly_density_minutes, density.days.sumOf { it.estimatedMinutes }))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            density.days.forEach { day ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                androidx.compose.ui.graphics.lerp(
                                    surface,
                                    primary,
                                    day.intensity,
                                ),
                            ),
                    )
                    Text(
                        text = day.date.dayOfWeek.getDisplayName(
                            TextStyle.NARROW,
                            Locale.forLanguageTag("tr"),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        text = day.estimatedMinutes.toString(),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
