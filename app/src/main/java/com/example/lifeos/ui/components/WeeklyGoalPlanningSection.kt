package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TimeBlockPlanner
import com.example.lifeos.domain.WeeklyGoalPlan
import com.example.lifeos.domain.WeeklyGoalPlanning
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val sessionDateFormat = DateTimeFormatter.ofPattern("d MMM EEE", Locale.forLanguageTag("tr-TR"))
private val sessionTimeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
internal fun WeeklyGoalPlanningSection(
    plans: List<WeeklyGoalPlan>,
    enabled: Boolean,
    onOpenSession: (Long) -> Unit,
) {
    if (plans.isEmpty()) return
    Text(stringResource(R.string.weekly_goal_heading), style = MaterialTheme.typography.titleSmall)
    plans.forEach { plan ->
        Text(plan.goal.title, style = MaterialTheme.typography.titleMedium)
        Text(plan.project.title)
        if (plan.goal.metricTarget > 0) {
            Text(stringResource(
                R.string.weekly_goal_progress, plan.progress.numerator, plan.progress.denominator,
            ))
        }
        if (plan.neededThisWeek != null) {
            Text(stringResource(
                R.string.weekly_goal_pace,
                plan.neededThisWeek,
                plan.goal.metricUnit ?: stringResource(R.string.weekly_goal_default_unit),
            ))
        }
        Text(stringResource(R.string.weekly_goal_work, plan.plannedTasks.size, plan.loggedMinutes))
        plan.plannedTasks.forEach { task ->
            val start = TimeBlockPlanner.timedBlockStart(task)
            val label = (start?.toLocalDate() ?: requireNotNull(task.date)).format(sessionDateFormat)
            val time = start?.format(sessionTimeFormat)
            val whenPlanned = if (time == null) label else "$label · $time"
            val status = stringResource(
                if (task.isCompleted) R.string.weekly_goal_completed else R.string.weekly_goal_planned,
            )
            Text(stringResource(R.string.weekly_goal_task, whenPlanned, task.title, status))
        }
        if (plan.goal.metricTarget == 0 || !plan.progress.isAchieved) {
            TextButton(onClick = { onOpenSession(plan.goal.id) }, enabled = enabled) {
                Text(stringResource(R.string.weekly_goal_open_slots))
            }
        }
    }
}

@Composable
internal fun GoalSessionDialog(
    goalId: Long,
    plan: WeeklyGoalPlan?,
    busy: Boolean,
    saveFailed: Boolean,
    onSchedule: (LocalDateTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val slots = plan?.slots.orEmpty()
    var selectedSlot by rememberSaveable(goalId) { mutableStateOf<String?>(null) }
    val selection = slots.firstOrNull { it.toString() == selectedSlot }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.weekly_goal_open_slots)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (plan != null) Text(plan.goal.title, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.weekly_goal_session_length, WeeklyGoalPlanning.SESSION_MINUTES))
                if (saveFailed) {
                    Text(stringResource(R.string.weekly_goal_save_failed), color = MaterialTheme.colorScheme.error)
                }
                if (slots.isEmpty()) {
                    Text(stringResource(R.string.weekly_goal_no_slots))
                } else {
                    LazyColumn(Modifier.heightIn(max = 280.dp).selectableGroup()) {
                        items(slots, key = { it.toString() }) { slot ->
                            val selected = slot == selection
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                                    selected = selected,
                                    onClick = { selectedSlot = slot.toString() },
                                    enabled = !busy,
                                    role = Role.RadioButton,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RadioButton(selected = selected, onClick = null, enabled = !busy)
                                Text(stringResource(
                                    R.string.weekly_goal_slot,
                                    slot.format(sessionDateFormat),
                                    slot.format(sessionTimeFormat),
                                    slot.plusMinutes(WeeklyGoalPlanning.SESSION_MINUTES.toLong()).format(sessionTimeFormat),
                                ))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { selection?.let(onSchedule) }, enabled = selection != null && !busy) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) }
        },
    )
}
