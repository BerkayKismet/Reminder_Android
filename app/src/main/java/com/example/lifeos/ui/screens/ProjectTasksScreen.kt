package com.example.lifeos.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.ui.attachment.LinkedAttachmentsButton
import com.example.lifeos.ui.catalog.ProjectPlanningViewModel
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.usecase.SaveDecisionNoteRequest
import com.example.lifeos.ui.DecisionNoteSaveStatus
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectTaskColumn
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenPrerequisite
import com.example.lifeos.domain.model.prerequisiteIds
import java.time.format.DateTimeFormatter
import java.util.Locale

private val followUpFormat = DateTimeFormatter.ofPattern(
    "d MMMM uuuu, HH:mm",
    Locale.forLanguageTag("tr-TR"),
)

@Composable
internal fun ProjectTasksScreen(
    project: Project,
    tasks: List<Task>,
    linkableTasks: List<Task>,
    linkedNotes: List<Task>,
    attachments: List<Attachment> = emptyList(),
    onOpenNote: (Task) -> Unit,
    people: List<Person>,
    planning: ProjectPlanningViewModel,
    onOpenProject: (Long) -> Unit,
    onBack: () -> Unit,
    onAddWaiting: () -> Unit,
    onSaveDecisionNote: (SaveDecisionNoteRequest, (DecisionNoteSaveStatus) -> Unit) -> Unit,
    onOpenTask: (Task) -> Unit,
    onMoveTask: (Long, ProjectTaskColumn, Boolean) -> Unit,
    historyContent: (@Composable () -> Unit)? = null,
) {
    var showLinkedNotes by rememberSaveable { mutableStateOf(false) }
    var showProjectNotes by rememberSaveable { mutableStateOf(false) }
    var addingDecisionNote by rememberSaveable { mutableStateOf(false) }
    var showBoard by rememberSaveable { mutableStateOf(true) }
    var responseTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    val names = remember(people) { people.associate { it.id to it.displayName } }
    val columns = remember(tasks) {
        tasks.filter(ProjectTaskColumn::contains).groupBy(ProjectTaskColumn::of)
    }
    val tasksById = remember(linkableTasks) { linkableTasks.associateBy(Task::id) }
    val taskCard: @Composable (Task, Boolean) -> Unit = { task, showColumn ->
        ProjectTaskCard(
            task = task,
            prerequisites = task.prerequisiteIds.mapNotNull(tasksById::get),
            showColumn = showColumn,
            personName = task.personId?.let(names::get),
            onOpenTask = { onOpenTask(task) },
            onMove = { onMoveTask(task.id, it, false) },
            onResolveResponse = { responseTaskId = task.id },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(project.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.navigate_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = showBoard,
                    onClick = { showBoard = true },
                    label = { Text(stringResource(R.string.project_board_view)) },
                )
                FilterChip(
                    selected = !showBoard,
                    onClick = { showBoard = false },
                    label = { Text(stringResource(R.string.project_list_view)) },
                )
            }
            Row(Modifier.padding(horizontal = 8.dp)) {
                TextButton(onClick = onAddWaiting, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.project_add_waiting))
                }
                TextButton(onClick = { showProjectNotes = true }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.project_decision_notes))
                }
            }

            ProjectPlanningActions(project, tasks, planning, onOpenTask, onOpenProject)
            historyContent?.invoke()
            LinkedAttachmentsButton(attachments)
            if (linkedNotes.isNotEmpty()) {
                TextButton(onClick = { showLinkedNotes = true }) {
                    Text(stringResource(R.string.note_link_backlinks))
                }
            }

            if (showBoard) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(ProjectTaskColumn.entries, key = { it.name }) { column ->
                        LazyColumn(
                            modifier = Modifier.width(240.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                Text(
                                    columnLabel(column),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.semantics { heading() },
                                )
                            }
                            val columnTasks = columns[column].orEmpty()
                            if (columnTasks.isEmpty()) {
                                item { Text(stringResource(R.string.project_column_empty)) }
                            }
                            items(columnTasks, key = Task::id) { taskCard(it, false) }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (tasks.isEmpty()) {
                        item { Text(stringResource(R.string.project_linked_tasks_empty)) }
                    }
                    items(tasks, key = Task::id) { taskCard(it, true) }
                }
            }
        }
    }

    if (showLinkedNotes) {
        AlertDialog(
            onDismissRequest = { showLinkedNotes = false },
            title = { Text(stringResource(R.string.note_link_backlinks)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(linkedNotes, key = Task::id) { note ->
                        TextButton(onClick = {
                            showLinkedNotes = false
                            onOpenNote(note)
                        }) { Text(note.title) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLinkedNotes = false }) { Text(stringResource(R.string.ok)) }
            },
        )
    }
    if (showProjectNotes) {
        val notes = tasks.filter { it.kind == LifeItemKind.NOTE }
        AlertDialog(
            onDismissRequest = { showProjectNotes = false },
            title = { Text(stringResource(R.string.project_decision_notes)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(notes, key = Task::id) { note ->
                        TextButton(onClick = {
                            showProjectNotes = false
                            onOpenTask(note)
                        }) { Text(note.title) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showProjectNotes = false
                    addingDecisionNote = true
                }) { Text(stringResource(R.string.project_add_decision_note)) }
            },
            dismissButton = {
                TextButton(onClick = { showProjectNotes = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (addingDecisionNote) {
        DecisionNoteDialog(
            source = null,
            projectId = project.id,
            linkedTasks = linkableTasks,
            onDismiss = {
                addingDecisionNote = false
                showProjectNotes = true
            },
            onOpenTask = onOpenTask,
            onSave = onSaveDecisionNote,
        )
    }

    tasks.firstOrNull { it.id == responseTaskId && ProjectTaskColumn.isWaitingForPerson(it) }?.let { task ->
        AlertDialog(
            onDismissRequest = { responseTaskId = null },
            title = { Text(stringResource(R.string.project_response_received)) },
            text = {
                Column {
                    Text(stringResource(R.string.project_response_next_step))
                    listOf(ProjectTaskColumn.NEXT, ProjectTaskColumn.INBOX).forEach { column ->
                        TextButton(onClick = {
                            responseTaskId = null
                            onMoveTask(task.id, column, true)
                        }) { Text(columnLabel(column)) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { responseTaskId = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun ProjectTaskCard(
    task: Task,
    prerequisites: List<Task>,
    showColumn: Boolean,
    personName: String?,
    onOpenTask: () -> Unit,
    onMove: (ProjectTaskColumn) -> Unit,
    onResolveResponse: () -> Unit,
) {
    val column = ProjectTaskColumn.of(task).takeIf { ProjectTaskColumn.contains(task) }
    var showActions by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f).clickable(onClick = onOpenTask).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(task.title, style = MaterialTheme.typography.titleSmall)
                if (prerequisites.isNotEmpty()) {
                    val remaining = prerequisites.filter(Task::isOpenPrerequisite)
                    Text(
                        stringResource(R.string.prerequisite_progress, remaining.size, prerequisites.size),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (remaining.isNotEmpty()) {
                        Text(remaining.joinToString("\n") { it.title }, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (showColumn && column != null) {
                    Text(columnLabel(column), style = MaterialTheme.typography.bodySmall)
                }
                if (column == ProjectTaskColumn.WAITING && personName != null) {
                    Text(
                        stringResource(R.string.project_waiting_for, personName),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (task.date != null && ProjectTaskColumn.hasFollowUp(task)) {
                    val dateTime = task.date.atTime(task.notificationTime)
                    Text(
                        stringResource(R.string.project_follow_up_at, dateTime.format(followUpFormat)),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (column != null) {
                Box {
                    IconButton(onClick = { showActions = true }) {
                        Icon(Icons.Default.MoreVert, stringResource(R.string.project_task_actions, task.title))
                    }
                    DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                        if (column == ProjectTaskColumn.WAITING) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.project_edit_follow_up)) },
                                onClick = {
                                    showActions = false
                                    onOpenTask()
                                },
                            )
                            if (ProjectTaskColumn.isWaitingForPerson(task)) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.project_response_received)) },
                                    onClick = {
                                        showActions = false
                                        onResolveResponse()
                                    },
                                )
                            }
                        }
                        ProjectTaskColumn.entries.filter { it != column }.forEach { target ->
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.project_move_task, columnLabel(target))) },
                                onClick = {
                                    showActions = false
                                    onMove(target)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun columnLabel(column: ProjectTaskColumn): String = stringResource(
    when (column) {
        ProjectTaskColumn.INBOX -> R.string.project_column_inbox
        ProjectTaskColumn.NEXT -> R.string.project_column_next
        ProjectTaskColumn.WAITING -> R.string.project_column_waiting
        ProjectTaskColumn.DONE -> R.string.project_column_done
    },
)
