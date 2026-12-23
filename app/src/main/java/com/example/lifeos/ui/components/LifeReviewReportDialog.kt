package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.LifeReview
import com.example.lifeos.domain.WeeklyAreaTotals
import com.example.lifeos.domain.model.Category
import com.example.lifeos.ui.LifeReviewState
import com.example.lifeos.ui.TaskShareHelper
import com.example.lifeos.ui.TaskUserAction
import java.time.format.DateTimeFormatter
import java.util.Locale

private val reportDateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("tr-TR"))

@Composable
internal fun LifeReviewReportDialog(
    review: LifeReview,
    state: LifeReviewState,
    onAction: (TaskUserAction) -> Unit,
    categories: List<Category>,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
) {
    var excludedAreas by rememberSaveable { mutableStateOf(arrayListOf<Long>()) }
    var showShare by rememberSaveable { mutableStateOf(false) }
    val areaNames = categories.associate { it.id to it.name }
    val areaIds = review.report.areas.keys.sortedBy { areaNames[it].orEmpty() }
    val selected = areaIds.filterNot(excludedAreas::contains)
    val shareable = selected.filter(review.shareableReport.areas::containsKey)
    val title = stringResource(R.string.weekly_insight_title)
    val dates = stringResource(
        R.string.life_review_dates,
        review.report.from.format(reportDateFormat),
        review.report.through.format(reportDateFormat),
    )
    val unknownArea = stringResource(R.string.life_review_unknown_area)

    val goalId = state.sessionGoalId
    if (goalId != null) {
        GoalSessionDialog(
            goalId = goalId,
            plan = state.goalPlans.firstOrNull { it.goal.id == goalId },
            busy = state.busy,
            saveFailed = state.sessionSaveFailed,
            onSchedule = { onAction(TaskUserAction.ScheduleGoalSession(it)) },
            onDismiss = { onAction(TaskUserAction.CloseGoalSession) },
        )
        return
    }

    if (showShare) {
        LifeReviewShareDialog(
            title = title,
            dates = dates,
            areas = shareable.associateWith { areaNames[it] ?: unknownArea },
            totals = review.shareableReport.areas,
            onDismiss = { showShare = false },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(dates)
                with(review.insight) {
                    Text(stringResource(
                        R.string.weekly_insight_body,
                        completedCount, openCount, overdueCount, habitStreakDays,
                    ))
                }
                Text(stringResource(
                    R.string.life_review_gtd_body,
                    review.inboxCount, review.waitingCount, review.somedayCount,
                ))
                Text(stringResource(
                    R.string.life_review_projects_body,
                    review.activeProjectCount, review.stalledProjects.size,
                ))
                review.stalledProjects.forEach { Text(it.title) }
                if (review.blockedOpenTasks.isNotEmpty()) {
                    Text(stringResource(R.string.life_review_blocked_body))
                    review.blockedOpenTasks.forEach { Text(it.title) }
                }
                if (review.overdueTasks.isNotEmpty()) {
                    Text(stringResource(R.string.life_review_overdue_tasks))
                    review.overdueTasks.take(5).forEach { Text(it.title) }
                }
                WeeklyGoalPlanningSection(state.goalPlans, enabled = !state.busy) {
                    onAction(TaskUserAction.OpenGoalSession(it))
                }
                if (areaIds.isEmpty()) {
                    Text(stringResource(R.string.life_review_no_areas))
                } else {
                    Text(stringResource(R.string.life_review_areas), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.life_review_time_source))
                    areaIds.forEach { id ->
                        val checked = id in selected
                        ReviewCheckbox(areaNames[id] ?: unknownArea, checked) { include ->
                            excludedAreas = ArrayList(
                                if (include) excludedAreas - id else excludedAreas + id,
                            )
                        }
                        if (checked) {
                            val totals = review.report.areas.getValue(id)
                            Text(reviewTime(totals))
                            Text(reviewTasks(totals))
                        }
                    }
                }
                TextButton(onClick = { showShare = true }, enabled = shareable.isNotEmpty()) {
                    Text(stringResource(R.string.life_review_share_sections))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onStart) {
                Text(stringResource(R.string.life_review_start_queue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun LifeReviewShareDialog(
    title: String,
    dates: String,
    areas: Map<Long, String>,
    totals: Map<Long, WeeklyAreaTotals>,
    onDismiss: () -> Unit,
) {
    var includeTime by rememberSaveable { mutableStateOf(false) }
    var includeTasks by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.life_review_share_sections)
    val selectedSections = includeTime || includeTasks
    val areaLines = if (selectedSections) areas.map { (id, name) ->
        val area = totals.getValue(id)
        listOfNotNull(
            name,
            if (includeTime) reviewTime(area) else null,
            if (includeTasks) reviewTasks(area) else null,
        ).joinToString("\n")
    } else emptyList()
    val shareText = (listOf(title, dates) + areaLines).joinToString("\n\n")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(shareTitle) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReviewCheckbox(stringResource(R.string.life_review_share_time), includeTime) { includeTime = it }
                ReviewCheckbox(stringResource(R.string.life_review_share_tasks), includeTasks) { includeTasks = it }
                if (selectedSections) Text(shareText)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { TaskShareHelper.shareText(context, title, shareText, shareTitle) },
                enabled = areaLines.isNotEmpty(),
            ) {
                Text(stringResource(R.string.life_review_share))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.life_review_back_to_report)) }
        },
    )
}

@Composable
private fun ReviewCheckbox(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label)
    }
}

@Composable
private fun reviewTime(totals: WeeklyAreaTotals) =
    stringResource(R.string.life_review_time_totals, totals.plannedMinutes, totals.loggedMinutes)

@Composable
private fun reviewTasks(totals: WeeklyAreaTotals) =
    stringResource(R.string.life_review_task_totals, totals.completedCount, totals.pendingCount)
