package com.example.lifeos.ui.components

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.TaskShareHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun TaskList(
    tasks: List<Task>,
    onTaskCompleted: (Long, Boolean) -> Unit,
    onTaskDeleted: (Task) -> Unit,
    onTaskDeletedCompletely: (Task) -> Unit,
    modifier: Modifier = Modifier,
    onTaskSkipped: (Task) -> Unit = onTaskDeleted,
    selectedCategoryFilter: Long? = null,
    categories: List<Category> = emptyList(),
    onTaskClick: (Task) -> Unit = {},
    onTaskLongClick: (Task) -> Unit = {},
    onTaskStarred: (Long) -> Unit = {},
    onTaskFocus: (Task) -> Unit = {},
    onTaskPostponeThisEvening: (Task) -> Unit = {},
    onOpenReminder: ((Long) -> Unit)? = null,
    onTaskCopyToDate: (Task, LocalDate) -> Unit = { _, _ -> },
    onSubTaskCompleted: (Long, String, Boolean) -> Unit = { _, _, _ -> },
    selectionMode: Boolean = false,
    selectedTaskIds: Set<Long> = emptySet(),
    onSelectionToggle: (Long) -> Unit = {},
    reorderEnabled: Boolean = false,
    onReorder: (List<Long>) -> Unit = {},
    showHeader: Boolean = true,
    showProgress: Boolean = true,
    useCard: Boolean = true,
) {
    var showDeleteDialog by remember { mutableStateOf(value = false) }
    var taskToDelete by remember { mutableStateOf<Task?>(null) }
    var taskToCopy by remember { mutableStateOf<Task?>(null) }
    val shareContext = LocalContext.current
    val density = LocalDensity.current
    val itemHeightPx = with(density) { 88.dp.toPx() }
    var displayTasks by remember(tasks) { mutableStateOf(tasks) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(tasks) {
        if (draggingIndex == null) {
            displayTasks = tasks
        }
    }

    fun moveTask(from: Int, to: Int) {
        displayTasks = displayTasks.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun moveTaskFromMenu(taskId: Long, offset: Int) {
        val from = displayTasks.indexOfFirst { it.id == taskId }
        val to = from + offset
        if (from >= 0 && to in displayTasks.indices) {
            moveTask(from, to)
            onReorder(displayTasks.map(Task::id))
        }
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = if (useCard) {
                Modifier.padding(20.dp)
            } else {
                Modifier
            },
        ) {
            if (showHeader) {
                TaskListHeader(
                    selectedCategoryFilter = selectedCategoryFilter,
                    categories = categories,
                    taskCount = tasks.size,
                )
            }

            if (showProgress && tasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val completedCount = tasks.count { it.isCompleted }
                val totalCount = tasks.size
                val progress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            R.string.completed_progress,
                            completedCount,
                            totalCount,
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (progress >= 1f) {
                        Text(
                            text = stringResource(R.string.all_tasks_done),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            if (showHeader || showProgress) {
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (tasks.isEmpty()) {
                if (showHeader) {
                    TaskListEmptyState(
                        selectedCategoryFilter = selectedCategoryFilter,
                        categories = categories,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    displayTasks.forEachIndexed { index, task ->
                        key(task.id) {
                            if (selectionMode) {
                                SelectionTaskItem(
                                    task = task,
                                    selected = selectedTaskIds.contains(task.id),
                                    onToggle = { onSelectionToggle(task.id) },
                                    categories = categories,
                                )
                            } else {
                                val isDragging = draggingIndex == index
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.graphicsLayer {
                                        if (isDragging) {
                                            translationY = dragOffsetY
                                            shadowElevation = 12f
                                            alpha = 0.96f
                                        }
                                    },
                                ) {
                                    if (reorderEnabled) {
                                        Icon(
                                            imageVector = Icons.Default.DragHandle,
                                            contentDescription = stringResource(
                                                R.string.reorder_handle_cd,
                                            ),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .padding(end = 4.dp)
                                                .pointerInput(tasks, task.id) {
                                                    detectVerticalDragGestures(
                                                        onDragStart = {
                                                            draggingIndex = displayTasks.indexOfFirst { it.id == task.id }
                                                        },
                                                        onVerticalDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffsetY += dragAmount
                                                            val shift =
                                                                (dragOffsetY / itemHeightPx).toInt()
                                                            if (shift != 0) {
                                                                val from = draggingIndex
                                                                    ?: return@detectVerticalDragGestures
                                                                val to = (from + shift)
                                                                    .coerceIn(
                                                                        0,
                                                                        displayTasks.lastIndex,
                                                                    )
                                                                if (to != from) {
                                                                    moveTask(from, to)
                                                                    draggingIndex = to
                                                                    dragOffsetY -=
                                                                        (to - from) * itemHeightPx
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            draggingIndex = null
                                                            dragOffsetY = 0f
                                                            onReorder(
                                                                displayTasks.map(Task::id),
                                                            )
                                                        },
                                                        onDragCancel = {
                                                            draggingIndex = null
                                                            dragOffsetY = 0f
                                                            displayTasks = tasks
                                                        },
                                                    )
                                                },
                                        )
                                    }
                                    SwipeToDeleteTaskItem(
                                        task = task,
                                        onCheckedChange = { isChecked ->
                                            onTaskCompleted(task.id, isChecked)
                                        },
                                        onDeleteClick = {
                                            taskToDelete = task
                                            showDeleteDialog = true
                                        },
                                        onClick = { onTaskClick(task) },
                                        onLongClick = { onTaskLongClick(task) },
                                        onStarClick = { onTaskStarred(task.id) },
                                        onFocusClick = { onTaskFocus(task) },
                                        onShareClick = {
                                            TaskShareHelper.share(shareContext, task)
                                        },
                                        onOpenReminder = onOpenReminder?.let { open -> { open(task.id) } },
                                        onPostponeThisEvening = {
                                            onTaskPostponeThisEvening(task)
                                        },
                                        onCopyClick = { taskToCopy = task },
                                        onSkipOccurrence = { onTaskSkipped(task) },
                                        onSubTaskCheckedChange = { subTaskId, isChecked ->
                                            onSubTaskCompleted(
                                                task.id,
                                                subTaskId,
                                                isChecked,
                                            )
                                        },
                                        categories = categories,
                                        modifier = Modifier.weight(1f),
                                        onMoveUp = if (reorderEnabled && index > 0) {
                                            { moveTaskFromMenu(task.id, -1) }
                                        } else {
                                            null
                                        },
                                        onMoveDown = if (reorderEnabled && index < displayTasks.lastIndex) {
                                            { moveTaskFromMenu(task.id, 1) }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (useCard) {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = reminderCardBorder(),
        ) {
            content()
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            content()
        }
    }

    val copyingTask = taskToCopy
    if (copyingTask != null) {
        val initialDate = copyingTask.date ?: LocalDate.now()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { taskToCopy = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onTaskCopyToDate(copyingTask, date)
                        }
                        taskToCopy = null
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToCopy = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                title = {
                    Text(
                        text = stringResource(R.string.copy_task_date_title),
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                    )
                },
            )
        }
    }

    val deletingTask = taskToDelete
    if (showDeleteDialog && (deletingTask != null)) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                taskToDelete = null
            },
            title = {
                Text(
                    stringResource(
                        if (deletingTask.isRepeating) {
                            R.string.skip_or_delete_repeating_title
                        } else {
                            R.string.delete_task_title
                        },
                    ),
                )
            },
            text = {
                Text(
                    text = if (deletingTask.isRepeating) {
                        stringResource(R.string.skip_or_delete_repeating_message)
                    } else {
                        stringResource(R.string.delete_task_message)
                    },
                )
            },
            confirmButton = {
                if (deletingTask.isRepeating) {
                    Column {
                        TextButton(
                            onClick = {
                                onTaskSkipped(deletingTask)
                                showDeleteDialog = false
                                taskToDelete = null
                            },
                        ) {
                            Text(stringResource(R.string.skip_this_occurrence))
                        }
                        TextButton(
                            onClick = {
                                onTaskDeletedCompletely(deletingTask)
                                showDeleteDialog = false
                                taskToDelete = null
                            },
                        ) {
                            Text(stringResource(R.string.delete_all_occurrences))
                        }
                    }
                } else {
                    TextButton(
                        onClick = {
                            onTaskDeleted(deletingTask)
                            showDeleteDialog = false
                            taskToDelete = null
                        },
                    ) {
                        Text(stringResource(R.string.delete))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        taskToDelete = null
                    },
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun TaskListHeader(
    selectedCategoryFilter: Long?,
    categories: List<Category>,
    taskCount: Int,
) {
    val title = if (selectedCategoryFilter != null) {
        categories.find { it.id == selectedCategoryFilter }?.name
            ?: stringResource(R.string.tasks_header, taskCount)
    } else {
        stringResource(R.string.tasks_header, taskCount)
    }

    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun TaskListEmptyState(
    selectedCategoryFilter: Long?,
    categories: List<Category>,
) {
    val hasCategory = (selectedCategoryFilter != null) &&
        categories.any { it.id == selectedCategoryFilter }

    EmptyState(
        title = if (hasCategory) {
            stringResource(R.string.no_tasks_for_category)
        } else {
            stringResource(R.string.no_tasks)
        },
        subtitle = if (hasCategory) {
            stringResource(R.string.no_tasks_for_category_subtitle)
        } else {
            stringResource(R.string.no_tasks_subtitle)
        },
        icon = Icons.Outlined.Inbox,
    )
}
