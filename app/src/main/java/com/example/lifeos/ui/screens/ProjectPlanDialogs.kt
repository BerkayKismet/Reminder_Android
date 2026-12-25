package com.example.lifeos.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.MilestonePreview
import com.example.lifeos.domain.ProjectTemplatePreview
import com.example.lifeos.domain.isProjectPlanningTask
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectMilestone
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.previewMilestone
import com.example.lifeos.domain.previewProjectTemplate
import com.example.lifeos.ui.catalog.ProjectPlanningStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
internal fun MilestoneEditor(
    project: Project,
    tasks: List<Task>,
    milestoneId: String,
    initial: ProjectMilestone?,
    status: ProjectPlanningStatus,
    onClose: () -> Unit,
    onClearError: () -> Unit,
    onSave: (MilestonePreview) -> Unit,
    onRemove: () -> Unit,
) {
    var title by rememberSaveable(milestoneId) { mutableStateOf(initial?.title.orEmpty()) }
    var day by rememberSaveable(milestoneId) {
        mutableLongStateOf((initial?.date ?: LocalDate.now()).toEpochDay())
    }
    var selected by rememberSaveable(milestoneId) { mutableStateOf(initial?.taskIds.orEmpty().toList()) }
    var preview by remember(milestoneId) { mutableStateOf<MilestonePreview?>(null) }
    var removing by rememberSaveable(milestoneId) { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(day)
    val currentPreview = preview
    val closePreview = {
        onClearError()
        preview = null
        removing = false
    }

    when {
        removing -> ProjectPlanDialog(
            R.string.project_remove_milestone, R.string.delete, status,
            onBack = closePreview, onConfirm = onRemove,
        ) {
            item { Text(stringResource(R.string.project_remove_milestone_description)) }
        }
        currentPreview != null -> ProjectPlanDialog(
            R.string.project_milestone_preview, R.string.save, status,
            onBack = closePreview, onConfirm = { onSave(currentPreview) },
        ) {
            item {
                NamedDate(currentPreview.milestone.title, currentPreview.milestone.date)
                if (currentPreview.changes.isEmpty()) {
                    Text(stringResource(R.string.project_no_date_changes))
                }
            }
            items(currentPreview.changes, key = { it.before.id }) { change ->
                Text(change.before.title, style = MaterialTheme.typography.titleSmall)
                if (change.before.date != change.after.date) {
                    Text(stringResource(
                        R.string.project_schedule_change,
                        projectDateLabel(change.before.date), projectDateLabel(change.after.date),
                    ))
                }
                if (change.before.deadlineDate != change.after.deadlineDate) {
                    Text(stringResource(
                        R.string.project_deadline_change,
                        projectDateLabel(change.before.deadlineDate), projectDateLabel(change.after.deadlineDate),
                    ))
                }
            }
        }
        else -> ProjectPlanDialog(
            if (initial == null) R.string.project_add_milestone else R.string.project_edit_milestone,
            R.string.project_preview, status,
            enabled = title.isNotBlank(),
            reviewing = false,
            onBack = onClose,
            onConfirm = {
                onClearError()
                preview = previewMilestone(project, tasks, ProjectMilestone(milestoneId, title, date, selected))
            },
        ) {
            item {
                PlanTitleField(R.string.project_milestone_title, title) { title = it }
                ProjectPlanDate(R.string.project_milestone_date, date) { day = it.toEpochDay() }
                Text(stringResource(R.string.project_milestone_task_scope))
            }
            items(tasks.filter(::isProjectPlanningTask), key = Task::id) { task ->
                val checked = task.id in selected
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(checked, role = Role.Checkbox) {
                            selected = if (it) selected + task.id else selected - task.id
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(end = 12.dp))
                    Text(task.title)
                }
            }
            if (initial != null) {
                item {
                    TextButton(onClick = { removing = true }) {
                        Text(stringResource(R.string.project_remove_milestone))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProjectTemplateDialog(
    project: Project,
    tasks: List<Task>,
    status: ProjectPlanningStatus,
    onClose: () -> Unit,
    onClearError: () -> Unit,
    onCreate: (ProjectTemplatePreview) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var preview by remember { mutableStateOf<ProjectTemplatePreview?>(null) }
    val date = LocalDate.ofEpochDay(day)
    val currentPreview = preview
    if (currentPreview == null) {
        ProjectPlanDialog(
            R.string.project_create_from_template, R.string.project_preview, status,
            enabled = title.isNotBlank(), reviewing = false, onBack = onClose,
            onConfirm = {
                onClearError()
                preview = previewProjectTemplate(project, tasks, title, date)
            },
        ) {
            item {
                PlanTitleField(R.string.project_title_label, title) { title = it }
                ProjectPlanDate(R.string.project_template_start, date) { day = it.toEpochDay() }
                Text(stringResource(R.string.project_template_scope))
            }
        }
    } else {
        val names = currentPreview.tasks.associate { it.sourceId to it.title }
        ProjectPlanDialog(
            R.string.project_template_preview, R.string.project_create_copy, status,
            onBack = {
                onClearError()
                preview = null
            },
            onConfirm = { onCreate(currentPreview) },
        ) {
            item {
                Text(currentPreview.title, style = MaterialTheme.typography.titleMedium)
                NamedDate(stringResource(R.string.project_template_start), currentPreview.start)
                currentPreview.sourceStart?.let {
                    NamedDate(stringResource(R.string.project_template_source_start), it)
                }
                currentPreview.targetDate?.let {
                    NamedDate(stringResource(R.string.project_template_target), it)
                }
            }
            items(currentPreview.milestones, key = { it.id }) { milestone ->
                NamedDate(milestone.title, milestone.date)
                if (milestone.taskIds.isNotEmpty()) {
                    Text(milestone.taskIds.joinToString(", ") { names.getValue(it) })
                }
            }
            if (currentPreview.tasks.isEmpty()) {
                item { Text(stringResource(R.string.project_linked_tasks_empty)) }
            }
            items(currentPreview.tasks, key = { it.sourceId }) { task ->
                Text(task.title, style = MaterialTheme.typography.titleSmall)
                NamedDate(stringResource(R.string.project_task_date), task.date)
                task.deadlineDate?.let { NamedDate(stringResource(R.string.project_template_target), it) }
                if (task.prerequisiteIds.isNotEmpty()) {
                    Text(stringResource(
                        R.string.project_template_prerequisites,
                        task.prerequisiteIds.joinToString(", ") { names.getValue(it) },
                    ))
                }
            }
        }
    }
}

@Composable
private fun NamedDate(label: String, date: LocalDate?) {
    Text(stringResource(R.string.project_plan_named_date, label, projectDateLabel(date)))
}

@Composable
private fun PlanTitleField(@StringRes label: Int, title: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = title,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
}

@Composable
internal fun ProjectPlanDate(
    @StringRes label: Int,
    date: LocalDate,
    enabled: Boolean = true,
    onChange: (LocalDate) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    TextButton(enabled = enabled, onClick = { picking = true }) { NamedDate(stringResource(label), date) }
    if (picking) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    enabled = picker.selectedDateMillis != null,
                    onClick = {
                        picker.selectedDateMillis?.let {
                            onChange(Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate())
                        }
                        picking = false
                    },
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state = picker) }
    }
}

@Composable
private fun ProjectPlanDialog(
    @StringRes title: Int,
    @StringRes confirm: Int,
    status: ProjectPlanningStatus,
    enabled: Boolean = true,
    reviewing: Boolean = true,
    onBack: () -> Unit,
    onConfirm: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val saving = status == ProjectPlanningStatus.SAVING
    AlertDialog(
        onDismissRequest = { if (!saving) onBack() },
        title = { Text(stringResource(title)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status == ProjectPlanningStatus.CHANGED || status == ProjectPlanningStatus.FAILED) {
                    item {
                        Text(
                            stringResource(
                                if (status == ProjectPlanningStatus.CHANGED) R.string.project_plan_changed
                                else R.string.project_plan_failed,
                            ),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                content()
            }
        },
        confirmButton = {
            Button(
                enabled = enabled && !saving && (!reviewing || status != ProjectPlanningStatus.CHANGED),
                onClick = onConfirm,
            ) { Text(stringResource(confirm)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onBack) { Text(stringResource(R.string.cancel)) }
        },
    )
}
