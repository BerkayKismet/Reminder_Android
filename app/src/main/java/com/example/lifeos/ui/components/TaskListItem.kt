package com.example.lifeos.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TaskCopyRules
import com.example.lifeos.domain.TaskDueStatus
import com.example.lifeos.domain.TimeBlockPlanner
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt
enum class DragAnchors {
    Start,
    Center,
    End
}

@Composable
fun SwipeToDeleteTaskItem(
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    categories: List<Category> = emptyList(),
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onStarClick: () -> Unit = {},
    onFocusClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onPostponeThisEvening: () -> Unit = {},
    onOpenReminder: (() -> Unit)? = null,
    onCopyClick: () -> Unit = {},
    onSkipOccurrence: () -> Unit = {},
    onSubTaskCheckedChange: (String, Boolean) -> Unit = { _, _ -> },
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    val density = LocalDensity.current
    val defaultActionSize = 80.dp
    val actionSizePx = with(density) { defaultActionSize.toPx() }

    val anchors = remember {
        DraggableAnchors {
            DragAnchors.Start at actionSizePx
            DragAnchors.Center at 0f
            DragAnchors.End at -actionSizePx
        }
    }

    val state = remember {
        AnchoredDraggableState(
            initialValue = DragAnchors.Center,
            anchors = anchors,
        )
    }
    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = state,
        positionalThreshold = { distance -> distance * 0.5f },
        animationSpec = spring(),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .anchoredDraggable(
                state = state,
                orientation = Orientation.Horizontal,
                flingBehavior = flingBehavior,
            ),
    ) {
        Row(
            modifier = Modifier.matchParentSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .width(defaultActionSize)
                    .fillMaxHeight()
                    .background(
                        if (task.isCompleted) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Default.Check else Icons.Default.Done,
                    contentDescription = null,
                    tint = if (task.isCompleted) {
                        MaterialTheme.colorScheme.onSecondary
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                )
            }
            Box(
                modifier = Modifier
                    .width(defaultActionSize)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.tertiary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Event,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiary,
                )
            }
        }

        val isOverdue = TaskDueStatus.isOverdue(task) && !task.isCompleted
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(state.requireOffset().roundToInt(), 0) },
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = if (task.isCompleted) {
                    MaterialTheme.colorScheme.surfaceContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                if (isOverdue) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.85f)),
                    )
                }
                TaskItemContent(
                    task = task,
                    onCheckedChange = onCheckedChange,
                    onDeleteClick = onDeleteClick,
                    categories = categories,
                    modifier = Modifier.weight(1f),
                    onClick = onClick,
                    onLongClick = onLongClick,
                    onStarClick = onStarClick,
                    onFocusClick = onFocusClick,
                    onShareClick = onShareClick,
                    onPostponeThisEvening = onPostponeThisEvening,
                    onOpenReminder = onOpenReminder,
                    onCopyClick = onCopyClick,
                    onSkipOccurrence = onSkipOccurrence,
                    onSubTaskCheckedChange = onSubTaskCheckedChange,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                )
            }
        }
    }

    LaunchedEffect(state.currentValue) {
        if (state.currentValue == state.targetValue) {
            when (state.currentValue) {
                DragAnchors.Start -> {
                    onCheckedChange(!task.isCompleted)
                    state.animateTo(DragAnchors.Center)
                }
                DragAnchors.End -> {
                    onPostponeThisEvening()
                    state.animateTo(DragAnchors.Center)
                }
                else -> Unit
            }
        }
    }
}

@Composable
internal fun SelectionTaskItem(
    task: Task,
    selected: Boolean,
    onToggle: () -> Unit,
    categories: List<Category>,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.medium,
        border = reminderCardBorder(selected = selected),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() },
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (task.isCompleted) {
                        TextDecoration.LineThrough
                    } else {
                        null
                    },
                )
                categories.find { (id) -> id == task.categoryId }?.name?.let { name ->
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun TaskItemContent(
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
    categories: List<Category>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onStarClick: () -> Unit = {},
    onFocusClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onPostponeThisEvening: () -> Unit = {},
    onOpenReminder: (() -> Unit)? = null,
    onCopyClick: () -> Unit = {},
    onSkipOccurrence: () -> Unit = {},
    onSubTaskCheckedChange: (String, Boolean) -> Unit = { _, _ -> },
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    var showMenu by remember { mutableStateOf(value = false) }
    val summary = taskRowSummary(task)
    val textColor by animateColorAsState(
        targetValue = when {
            task.isCompleted -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "taskTextColor",
    )
    val metaColor = MaterialTheme.colorScheme.onSurfaceVariant
    val category = categories.find { (id) -> id == task.categoryId }
    val planRange = TimeBlockPlanner.plannedTimeRange(task)
    val metaParts = buildList {
        // Satır tek satıra kısalır; plan saati en başta kalır.
        if (task.kind == LifeItemKind.EVENT && task.allDayEventDays != null) {
            add(stringResource(R.string.plan_week_all_day))
        } else if (planRange != null) {
            add(stringResource(R.string.plan_week_range, planRange.first.toString(), planRange.second.toString()))
        }
        if (task.kind == LifeItemKind.EVENT) {
            add(stringResource(R.string.kind_event))
        }
        category?.name?.let(::add)
        if (task.tags.isNotEmpty()) {
            add(task.tags.joinToString(" · "))
        }
        val estimateMinutes = task.estimatedMinutes?.takeIf { it > 0 }
        when {
            task.loggedMinutes > 0 && estimateMinutes != null ->
                add(
                    stringResource(
                        R.string.focus_compare,
                        task.loggedMinutes,
                        estimateMinutes,
                    ),
                )
            task.loggedMinutes > 0 ->
                add(stringResource(R.string.focus_logged_only, task.loggedMinutes))
            estimateMinutes != null ->
                add(stringResource(R.string.estimated_minutes_chip, estimateMinutes))
        }
        if (task.personId != null) {
            add(stringResource(R.string.people_menu))
        }
        if (task.assetId != null) {
            add(stringResource(R.string.assets_menu))
        }
        if (task.sharedListId != null) {
            add(stringResource(R.string.shared_lists_menu))
        }
        if (task.hasNotification && planRange == null) {
            add(task.notificationTime.toString())
        } else if (task.hasNotification && task.notificationTime != task.planTime) {
            add(stringResource(R.string.notification_time_value, task.notificationTime.toString()))
        }
        task.scheduleZoneId?.replace('_', ' ')?.let { zone ->
            // Aralık cihaz saatindedir; dilim adı kendi yerel saatiyle yazılır.
            add(if (planRange != null) "${task.planTime} $zone" else zone)
        }
        if (task.isRepeating) {
            add(repeatTypeLabel(task.repeatType))
        }
    }

    Row(
        modifier = modifier
            .semantics { stateDescription = summary }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        val completionLabel = stringResource(R.string.task_completion_label, task.title)
        Checkbox(
            checked = task.isCompleted,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = completionLabel },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 12.dp, end = 4.dp),
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (task.isCompleted) {
                    TextDecoration.LineThrough
                } else {
                    null
                },
                color = textColor,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.labelMedium,
                color = metaColor,
                modifier = Modifier.padding(top = 3.dp).clearAndSetSemantics {},
            )
            task.deadlineDate?.let { deadline ->
                val missed = task.missesDeadline(java.time.LocalDate.now())
                Text(
                    text = stringResource(
                        if (missed) R.string.task_deadline_missed else R.string.task_deadline_label,
                        deadline.format(
                            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                                .withLocale(Locale.forLanguageTag("tr-TR")),
                        ),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (missed) MaterialTheme.colorScheme.error else metaColor,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = metaColor,
                    modifier = Modifier.padding(top = 3.dp),
                    maxLines = 1,
                )
            }
            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp),
                    maxLines = 1,
                )
            }
            if (task.subtasks.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    task.subtasks.forEach { (id, title, isCompleted) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = isCompleted,
                                    role = Role.Checkbox,
                                    onValueChange = { checked -> onSubTaskCheckedChange(id, checked) },
                                ),
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Checkbox(checked = isCompleted, onCheckedChange = null)
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (isCompleted) {
                                    TextDecoration.LineThrough
                                } else {
                                    null
                                },
                                color = if (isCompleted) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }
        if (task.isStarred) {
            IconButton(onClick = onStarClick) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = stringResource(R.string.unstar_task),
                    tint = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        Box {
            IconButton(
                onClick = { showMenu = true },
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.task_actions, task.title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                shape = MaterialTheme.shapes.large,
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (task.isStarred) R.string.unstar_task else R.string.star_task,
                            ),
                        )
                    },
                    onClick = {
                        showMenu = false
                        onStarClick()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.share_task)) },
                    onClick = {
                        showMenu = false
                        onShareClick()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.focus_menu)) },
                    onClick = {
                        showMenu = false
                        onFocusClick()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(stringResource(if (task.isCompleted) R.string.task_reopen_action else R.string.notification_complete))
                    },
                    onClick = {
                        showMenu = false
                        onCheckedChange(!task.isCompleted)
                    },
                )
                if (onMoveUp != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.task_move_up)) },
                        onClick = {
                            showMenu = false
                            onMoveUp()
                        },
                    )
                }
                if (onMoveDown != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.task_move_down)) },
                        onClick = {
                            showMenu = false
                            onMoveDown()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.reschedule_this_evening)) },
                    onClick = {
                        showMenu = false
                        onPostponeThisEvening()
                    },
                )
                if (onOpenReminder != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.reminder_history)) },
                        onClick = {
                            showMenu = false
                            onOpenReminder()
                        },
                    )
                }
                if (TaskCopyRules.canCopy(task)) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.copy_task)) },
                        onClick = {
                            showMenu = false
                            onCopyClick()
                        },
                    )
                }
                if (task.repeatType != RepeatType.AFTER_COMPLETION && (task.isRepeating || task.seriesId != null)) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.skip_this_occurrence)) },
                        onClick = {
                            showMenu = false
                            onSkipOccurrence()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete)) },
                    onClick = {
                        showMenu = false
                        onDeleteClick()
                    },
                )
            }
        }
    }
}

@Composable
internal fun taskRowSummary(task: Task): String {
    val status = stringResource(
        when {
            task.isCompleted -> R.string.task_state_completed
            TaskDueStatus.isOverdue(task) -> R.string.task_overdue_badge
            else -> R.string.task_state_open
        },
    )
    val date = task.date?.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag("tr-TR")),
    ) ?: stringResource(R.string.task_state_undated)
    val progress = if (task.subtasks.isNotEmpty()) {
        stringResource(R.string.task_accessible_subtasks, task.completedSubtaskCount, task.subtasks.size)
    } else {
        null
    }
    return listOfNotNull(status, date, progress).joinToString(" · ")
}

@Composable
private fun repeatTypeLabel(repeatType: RepeatType): String {
    return when (repeatType) {
        RepeatType.DAILY -> stringResource(R.string.daily)
        RepeatType.WEEKLY -> stringResource(R.string.weekly)
        RepeatType.MONTHLY -> stringResource(R.string.monthly)
        RepeatType.YEARLY -> stringResource(R.string.yearly)
        RepeatType.CUSTOM -> stringResource(R.string.custom)
        RepeatType.AFTER_COMPLETION -> stringResource(R.string.repeat_after_completion)
        RepeatType.NONE -> ""
    }
}
