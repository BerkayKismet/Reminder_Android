package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AgendaSection(
    tasks: List<Task>,
    categories: List<Category>,
    onTaskCompleted: (Long, Boolean) -> Unit,
    onTaskDeleted: (Task) -> Unit,
    onTaskDeletedCompletely: (Task) -> Unit,
    onTaskClick: (Task) -> Unit,
    modifier: Modifier = Modifier,
    onTaskSkipped: (Task) -> Unit = onTaskDeleted,
    overdueTasks: List<Task> = emptyList(),
    onTaskFocus: (Task) -> Unit = {},
    onTaskLongClick: (Task) -> Unit = {},
    onTaskStarred: (Long) -> Unit = {},
    onTaskPostponeThisEvening: (Task) -> Unit = {},
    onOpenReminder: ((Long) -> Unit)? = null,
    onTaskCopyToDate: (Task, LocalDate) -> Unit = { _, _ -> },
    onSubTaskCompleted: (Long, String, Boolean) -> Unit = { _, _, _ -> },
    selectionMode: Boolean = false,
    selectedTaskIds: Set<Long> = emptySet(),
    onSelectionToggle: (Long) -> Unit = {},
) {
    val grouped = remember(tasks) {
        tasks.mapNotNull { task -> task.date?.let { it to task } }
            .groupBy({ it.first }, { it.second })
            .toSortedMap()
    }
    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.forLanguageTag("tr"))
    }
    val isEmpty = overdueTasks.isEmpty() && grouped.isEmpty()

    AppSurface(modifier = modifier, contentPadding = 22.dp) {
        Text(
            text = stringResource(R.string.agenda_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.agenda_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )

        if (isEmpty) {
            EmptyState(
                title = stringResource(R.string.agenda_empty),
                subtitle = stringResource(R.string.agenda_empty_subtitle),
                icon = Icons.Outlined.DateRange,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                if (overdueTasks.isNotEmpty()) {
                    Column {
                        Text(
                            text = stringResource(
                                R.string.agenda_overdue,
                                overdueTasks.size,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                        TaskList(
                            tasks = overdueTasks,
                            onTaskCompleted = onTaskCompleted,
                            onTaskDeleted = onTaskDeleted,
                            onTaskDeletedCompletely = onTaskDeletedCompletely,
                            onTaskSkipped = onTaskSkipped,
                            onTaskClick = onTaskClick,
                            onTaskFocus = onTaskFocus,
                            onTaskLongClick = onTaskLongClick,
                            onTaskStarred = onTaskStarred,
                            onTaskPostponeThisEvening = onTaskPostponeThisEvening,
                            onOpenReminder = onOpenReminder,
                            onTaskCopyToDate = onTaskCopyToDate,
                            onSubTaskCompleted = onSubTaskCompleted,
                            selectionMode = selectionMode,
                            selectedTaskIds = selectedTaskIds,
                            onSelectionToggle = onSelectionToggle,
                            categories = categories,
                            showHeader = false,
                            showProgress = false,
                            useCard = false,
                        )
                    }
                }

                grouped.forEach { [date, dayTasks] ->
                    key(date) {
                        Column {
                            Text(
                                text = formatAgendaDate(date, dateFormatter),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                            TaskList(
                                tasks = dayTasks,
                                onTaskCompleted = onTaskCompleted,
                                onTaskDeleted = onTaskDeleted,
                                onTaskDeletedCompletely = onTaskDeletedCompletely,
                                onTaskSkipped = onTaskSkipped,
                                onTaskClick = onTaskClick,
                                onTaskFocus = onTaskFocus,
                                onTaskLongClick = onTaskLongClick,
                                onTaskStarred = onTaskStarred,
                                onTaskPostponeThisEvening = onTaskPostponeThisEvening,
                                onOpenReminder = onOpenReminder,
                                onTaskCopyToDate = onTaskCopyToDate,
                                onSubTaskCompleted = onSubTaskCompleted,
                                selectionMode = selectionMode,
                                selectedTaskIds = selectedTaskIds,
                                onSelectionToggle = onSelectionToggle,
                                categories = categories,
                                showHeader = false,
                                showProgress = false,
                                useCard = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun formatAgendaDate(date: LocalDate, formatter: DateTimeFormatter): String {
    val today = LocalDate.now()
    return when (date) {
        today -> stringResource(R.string.agenda_today)
        today.plusDays(1) -> stringResource(R.string.agenda_tomorrow)
        else -> date.format(formatter).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("tr")) else it.toString()
        }
    }
}
