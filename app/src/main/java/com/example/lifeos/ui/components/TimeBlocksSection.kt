package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TimeBlockPlanner
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TimeBlocksSection(
    tasks: List<Task>,
    date: LocalDate,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(tasks, date) { TimeBlockPlanner.blocksForDay(tasks, date) }
    val allDayEvents = remember(tasks, date) { TimeBlockPlanner.allDayEventsForDay(tasks, date) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    AppSurface(modifier = modifier, contentPadding = 16.dp) {
        Text(
            text = stringResource(R.string.time_blocks_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        allDayEvents.forEach { event ->
            Text(
                text = stringResource(R.string.event_all_day_title, event.title),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (blocks.isEmpty()) {
            Text(
                text = stringResource(R.string.time_blocks_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                blocks.forEach { block ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val end = if (block.endsAtDayBoundary) "24:00" else block.end.format(timeFormatter)
                        Text(
                            text = "${block.start.format(timeFormatter)}–$end",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = block.task.title,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = "${block.minutes} dk",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
