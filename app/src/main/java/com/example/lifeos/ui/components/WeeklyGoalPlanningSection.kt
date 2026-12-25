package com.example.lifeos.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.lifeos.R
import com.example.lifeos.domain.TimeBlockPlanner
import com.example.lifeos.domain.WeeklyGoalPlan
import java.time.format.DateTimeFormatter
import java.util.Locale

private val sessionDateFormat = DateTimeFormatter.ofPattern("d MMM EEE", Locale.forLanguageTag("tr-TR"))
private val sessionTimeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
internal fun WeeklyGoalPlanningSection(plans: List<WeeklyGoalPlan>) {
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
    }
}
