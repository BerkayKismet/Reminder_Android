package com.example.lifeos.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.R
import com.example.lifeos.domain.isProjectPlanningTask
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectMilestone
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenPrerequisite
import com.example.lifeos.ui.catalog.ProjectPlanningViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val projectDateFormat = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.forLanguageTag("tr-TR"))

@Composable
internal fun projectDateLabel(date: LocalDate?): String =
    date?.format(projectDateFormat) ?: stringResource(R.string.project_undated)

@Composable
internal fun ProjectPlanningActions(
    project: Project,
    tasks: List<Task>,
    planning: ProjectPlanningViewModel,
    onOpenTask: (Task) -> Unit,
    onOpenProject: (Long) -> Unit,
) {
    var showMilestones by rememberSaveable { mutableStateOf(false) }
    var showTemplate by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val status by planning.status.collectAsStateWithLifecycle()

    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        TextButton(onClick = { showMilestones = true }, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.project_milestones))
        }
        TextButton(onClick = { showTemplate = true }, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.project_create_from_template))
        }
    }

    val milestoneId = editingId
    when {
        milestoneId != null -> {
            val initial = project.milestones.firstOrNull { it.id == milestoneId }
            val close = {
                planning.clearError()
                editingId = null
            }
            MilestoneEditor(
                project = project,
                tasks = tasks,
                milestoneId = milestoneId,
                initial = initial,
                status = status,
                onClose = close,
                onClearError = planning::clearError,
                onSave = { planning.save(it, close) },
                onRemove = { planning.remove(project.id, milestoneId, close) },
            )
        }
        showMilestones -> ProjectMilestonesDialog(
            milestones = project.milestones,
            tasks = tasks,
            onClose = { showMilestones = false },
            onAdd = { editingId = UUID.randomUUID().toString() },
            onEdit = { editingId = it },
            onOpenTask = {
                showMilestones = false
                onOpenTask(it)
            },
        )
        showTemplate -> ProjectTemplateDialog(
            project = project,
            tasks = tasks,
            status = status,
            onClose = {
                planning.clearError()
                showTemplate = false
            },
            onClearError = planning::clearError,
            onCreate = { preview ->
                planning.create(preview) { id ->
                    showTemplate = false
                    onOpenProject(id)
                }
            },
        )
    }
}

@Composable
private fun ProjectMilestonesDialog(
    milestones: List<ProjectMilestone>,
    tasks: List<Task>,
    onClose: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onOpenTask: (Task) -> Unit,
) {
    val remainingById = tasks.filter {
        isProjectPlanningTask(it) && it.isOpenPrerequisite
    }.associateBy(Task::id)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.project_milestones)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (milestones.isEmpty()) {
                    item { Text(stringResource(R.string.project_no_milestones)) }
                }
                items(milestones.sortedBy(ProjectMilestone::date), key = ProjectMilestone::id) { milestone ->
                    val remaining = milestone.taskIds.mapNotNull(remainingById::get)
                    Column {
                        Text(milestone.title, style = MaterialTheme.typography.titleMedium)
                        Text(projectDateLabel(milestone.date))
                        Text(stringResource(R.string.project_milestone_remaining, remaining.size))
                        remaining.forEach { task ->
                            Text(
                                task.title,
                                Modifier.fillMaxWidth()
                                    .clickable(onClick = { onOpenTask(task) })
                                    .padding(vertical = 14.dp),
                            )
                        }
                        TextButton(onClick = { onEdit(milestone.id) }) {
                            Text(stringResource(R.string.project_edit_milestone))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAdd) { Text(stringResource(R.string.project_add_milestone)) }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
        },
    )
}
