package com.example.lifeos.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.MedicationDoseCalculator
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.MedicationDoseStatus
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TodayHabitStatus
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun HabitRow(
    status: TodayHabitStatus,
    category: Category?,
    onToggle: () -> Unit,
    onOpenCalendar: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (status.isDoneForToday) 0.62f else 1f }
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(
            onClick = onToggle,
            enabled = !status.isPaused && (status.needsCompletion || status.hasQuickCompletion || status.habit.isMedication),
        ) {
            Icon(
                imageVector = if (status.isDoneForToday) {
                    Icons.Outlined.CheckCircle
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = stringResource(R.string.habit_toggle_cd),
                tint = if (status.isDoneForToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = status.habit.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (status.isDoneForToday) {
                    TextDecoration.LineThrough
                } else {
                    TextDecoration.None
                },
            )
            if (status.isPaused) {
                Text(
                    stringResource(R.string.habit_pause_day),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            val medicationStatusLabel = if (status.habit.isMedication && !status.isDoneForToday) {
                when (MedicationDoseCalculator.status(status)) {
                    MedicationDoseStatus.UPCOMING ->
                        stringResource(R.string.medication_status_upcoming)
                    MedicationDoseStatus.DUE ->
                        stringResource(R.string.medication_status_due)
                    MedicationDoseStatus.MISSED ->
                        stringResource(R.string.medication_status_missed)
                    MedicationDoseStatus.TAKEN ->
                        stringResource(R.string.medication_status_taken)
                    MedicationDoseStatus.NONE -> ""
                }
            } else {
                ""
            }
            val subtitle = buildString {
                category?.let { append(it.icon); append(' '); append(it.name) }
                if (status.hasWeeklyTarget) {
                    if (isNotEmpty()) append(" · ")
                    append(
                        stringResource(
                            R.string.habit_week_progress,
                            status.weekDaysDone,
                            status.targetPerWeek,
                        ),
                    )
                    if (status.isWeekGoalMet) {
                        append(" · ")
                        append(stringResource(R.string.habit_week_goal_met))
                    }
                }
                if (!status.isPaused) {
                    if (isNotEmpty()) append(" · ")
                    append("${status.completionCount}/${status.targetPerDay}")
                }
                if (status.streakDays > 0) {
                    if (isNotEmpty()) append(" · ")
                    append(stringResource(R.string.habit_streak_days, status.streakDays))
                }
                status.habit.doseLabel?.takeIf {
            status.habit.isMedication
        }?.let { dose ->
                    if (isNotEmpty()) append(" · ")
                    append(dose)
                }
                if (medicationStatusLabel.isNotEmpty()) {
                    if (isNotEmpty()) append(" · ")
                    append(medicationStatusLabel)
                }
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!status.habit.isMedication) {
            IconButton(onClick = onOpenCalendar) {
                Icon(Icons.Outlined.DateRange, contentDescription = stringResource(R.string.habit_calendar))
            }
        }
    }
}

@Composable
internal fun NoteRow(
    note: Task,
    category: Category?,
    onPromote: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = note.title,
                style = MaterialTheme.typography.bodyLarge,
            )
            val meta = buildList {
                category?.let { add("${it.icon} ${it.name}") }
                if (note.description.isNotBlank()) {
                    add(note.description.take(48))
                }
            }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (note.decisionNote != null) return@Row
        TextButton(onClick = onPromote) {
            Icon(
                imageVector = Icons.Outlined.TaskAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(stringResource(R.string.note_promote_to_task))
        }
    }
}

@Composable
internal fun ContactDueRow(
    person: Person,
    onMarkContacted: () -> Unit,
    onOpenPeople: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPeople)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person.displayName,
                style = MaterialTheme.typography.bodyLarge,
            )
            person.relationLabel?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onMarkContacted) {
            Text(stringResource(R.string.person_mark_contacted))
        }
    }
}

@Composable
internal fun MaintenanceDueRow(
    asset: Asset,
    onOpenAssets: () -> Unit,
    onCreateReminder: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAssets)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = asset.displayName,
                style = MaterialTheme.typography.bodyLarge,
            )
            asset.nextMaintenanceAt?.let { next ->
                Text(
                    text = next.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onCreateReminder) {
            Text(stringResource(R.string.asset_create_maintenance))
        }
    }
}

@Composable
internal fun TodayTaskRow(
    task: Task,
    category: Category?,
    onCompleted: () -> Unit,
    onClick: () -> Unit,
    subtitleOverride: String? = null,
    isSuggested: Boolean = false,
    focusReason: String? = null,
    showDate: Boolean = false,
    onPostponeTomorrow: (() -> Unit)? = null,
    onPostponeThisEvening: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (task.isCompleted) 0.62f else 1f }
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onCompleted) {
            Icon(
                imageVector = if (task.isCompleted) {
                    Icons.Outlined.CheckCircle
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = stringResource(R.string.notification_complete),
                tint = if (task.isCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            if (isSuggested) {
                Text(
                    text = stringResource(R.string.today_now_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (task.isCompleted) {
                    TextDecoration.LineThrough
                } else {
                    TextDecoration.None
                },
            )
            val date = if (showDate) {
                task.date?.let { value ->
                    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                        .withLocale(LocalConfiguration.current.locales[0])
                    value.format(formatter)
                }
            } else {
                null
            }
            val meta = buildList {
                date?.let { add(it) }
                category?.let { add("${it.icon} ${it.name}") }
                if (!subtitleOverride.isNullOrBlank()) {
                    add(subtitleOverride)
                } else {
                    add(task.notificationTime.toString().take(5))
                }
                focusReason?.let(::add)
            }.joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!task.isCompleted &&
            ((onPostponeThisEvening != null) || (onPostponeTomorrow != null))
        ) {
            Column(horizontalAlignment = Alignment.End) {
                onPostponeThisEvening?.let { postponeEvening ->
                    TextButton(onClick = postponeEvening) {
                        Text(stringResource(R.string.reschedule_this_evening))
                    }
                }
                onPostponeTomorrow?.let { postponeTomorrow ->
                    TextButton(onClick = postponeTomorrow) {
                        Text(stringResource(R.string.reschedule_tomorrow))
                    }
                }
            }
        }
    }
}
