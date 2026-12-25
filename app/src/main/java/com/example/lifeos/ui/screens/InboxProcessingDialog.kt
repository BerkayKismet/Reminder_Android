package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.InboxTaskPlacement
import com.example.lifeos.ui.InboxWriteState
import com.example.lifeos.ui.TaskUserAction
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun InboxProcessingDialog(
    queue: List<Task>,
    projects: List<Project>,
    people: List<Person>,
    writeState: InboxWriteState,
    onAction: (TaskUserAction) -> Unit,
    onClose: () -> Unit,
) {
    var skippedIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    val remaining = queue.filter { it.id !in skippedIds && it.id != writeState.savedTaskId }
    val task = remaining.firstOrNull()
    if (task == null) {
        AlertDialog(
            onDismissRequest = onClose,
            title = { Text(stringResource(R.string.inbox_process_open)) },
            text = { Text(stringResource(R.string.inbox_process_empty)) },
            confirmButton = {
                TextButton(onClick = onClose) { Text(stringResource(R.string.inbox_process_close)) }
            },
        )
        return
    }

    key(task.id) {
        InboxTaskForm(
            task = task,
            remaining = remaining.size,
            projects = projects,
            people = people,
            saving = writeState.saving,
            failed = writeState.failedTaskId == task.id,
            onSave = { title, description, placement ->
                onAction(TaskUserAction.ProcessInboxTask(task, title, description, placement))
            },
            onSkip = { skippedIds = skippedIds + task.id },
            onClose = onClose,
        )
    }
}

private enum class PlacementOption(val label: Int) {
    PLAN(R.string.inbox_process_plan),
    PROJECT(R.string.inbox_process_project),
    WAITING(R.string.inbox_process_waiting),
}

@Composable
private fun InboxTaskForm(
    task: Task,
    remaining: Int,
    projects: List<Project>,
    people: List<Person>,
    saving: Boolean,
    failed: Boolean,
    onSave: (String, String, InboxTaskPlacement) -> Unit,
    onSkip: () -> Unit,
    onClose: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(task.title) }
    var description by rememberSaveable { mutableStateOf(task.description) }
    var option by rememberSaveable { mutableStateOf(PlacementOption.PLAN) }
    var dateDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var projectId by rememberSaveable { mutableStateOf(task.projectId) }
    var personId by rememberSaveable { mutableStateOf(task.personId) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(dateDay)
    val selectedProject = projects.firstOrNull { it.id == projectId }
    val selectedPerson = people.firstOrNull { it.id == personId }
    val placement = when (option) {
        PlacementOption.PLAN -> InboxTaskPlacement.Plan(date)
        PlacementOption.PROJECT -> selectedProject?.let { InboxTaskPlacement.Project(it.id) }
        PlacementOption.WAITING ->
            if (personId == null || selectedPerson != null) InboxTaskPlacement.Waiting(personId) else null
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onClose() },
        title = { Text(stringResource(R.string.inbox_process_open)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.inbox_process_remaining, remaining))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.inbox_process_title)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    singleLine = true,
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.inbox_process_description)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    maxLines = 4,
                )
                InboxChoice(stringResource(option.label), !saving) { dismiss ->
                    PlacementOption.entries.forEach { choice ->
                        DropdownMenuItem(
                            text = { Text(stringResource(choice.label)) },
                            onClick = {
                                option = choice
                                dismiss()
                            },
                        )
                    }
                }
                when (option) {
                    PlacementOption.PLAN -> TextButton(
                        onClick = { showDatePicker = true },
                        enabled = !saving,
                    ) {
                        Text(stringResource(
                            R.string.inbox_process_date,
                            date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                        ))
                    }
                    PlacementOption.PROJECT -> {
                        if (projects.isEmpty()) Text(stringResource(R.string.inbox_process_no_projects))
                        else InboxChoice(
                            selectedProject?.title ?: stringResource(R.string.inbox_process_pick_project),
                            !saving,
                        ) { dismiss ->
                            projects.forEach { project ->
                                DropdownMenuItem(
                                    text = { Text(project.title) },
                                    onClick = {
                                        projectId = project.id
                                        dismiss()
                                    },
                                )
                            }
                        }
                    }
                    PlacementOption.WAITING -> InboxChoice(
                        selectedPerson?.displayName ?: stringResource(R.string.inbox_process_pick_person),
                        !saving,
                    ) { dismiss ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.inbox_process_no_person)) },
                            onClick = {
                                personId = null
                                dismiss()
                            },
                        )
                        people.forEach { person ->
                            DropdownMenuItem(
                                text = { Text(person.displayName) },
                                onClick = {
                                    personId = person.id
                                    dismiss()
                                },
                            )
                        }
                    }
                }
                if (failed) Text(
                    text = stringResource(R.string.inbox_process_error),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { placement?.let { onSave(title, description, it) } },
                enabled = !saving && title.isNotBlank() && placement != null,
            ) { Text(stringResource(if (saving) R.string.inbox_process_saving else R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onClose, enabled = !saving) {
                Text(stringResource(R.string.inbox_process_close))
            }
            TextButton(onClick = onSkip, enabled = !saving) {
                Text(stringResource(R.string.inbox_process_skip))
            }
        },
    )

    if (showDatePicker) {
        InboxDatePicker(
            date = date,
            onDismiss = { showDatePicker = false },
            onDate = {
                dateDay = it.toEpochDay()
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun InboxChoice(
    label: String,
    enabled: Boolean,
    items: @Composable (() -> Unit) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = enabled) { Text(label) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items { expanded = false }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InboxDatePicker(
    date: LocalDate,
    onDismiss: () -> Unit,
    onDate: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onDate(Instant.ofEpochMilli(millis).atOffset(ZoneOffset.UTC).toLocalDate())
                    }
                },
                enabled = state.selectedDateMillis != null,
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    ) { DatePicker(state = state) }
}
