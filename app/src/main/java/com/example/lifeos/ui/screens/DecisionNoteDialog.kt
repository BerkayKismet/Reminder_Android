package com.example.lifeos.ui.screens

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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.DecisionEntry
import com.example.lifeos.domain.model.DecisionNote
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.SaveDecisionNoteRequest
import com.example.lifeos.ui.DecisionNoteSaveStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val reviewDateFormat = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.forLanguageTag("tr-TR"))
private const val MILLIS_PER_DAY = 86_400_000L

private val entriesSaver = Saver<List<DecisionEntry>, ArrayList<String>>(
    save = { entries ->
        ArrayList(entries.flatMap { listOf(it.id, it.text, it.responsible, it.taskId?.toString().orEmpty()) })
    },
    restore = { entries -> entries.chunked(4).map { DecisionEntry(it[0], it[1], it[2], it[3].toLongOrNull()) } },
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun DecisionNoteDialog(
    source: Task?,
    projectId: Long?,
    linkedTasks: List<Task>,
    onDismiss: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onSave: (SaveDecisionNoteRequest, (DecisionNoteSaveStatus) -> Unit) -> Unit,
) {
    val original = remember(source?.id) { source?.decisionNote }
    val meeting = source?.kind == LifeItemKind.EVENT
    val creationId = rememberSaveable { UUID.randomUUID().toString() }
    var title by rememberSaveable { mutableStateOf(source?.title.orEmpty()) }
    var agenda by rememberSaveable { mutableStateOf(original?.agenda.orEmpty()) }
    var options by rememberSaveable { mutableStateOf(original?.options.orEmpty()) }
    var rationale by rememberSaveable { mutableStateOf(original?.rationale.orEmpty()) }
    var entries by rememberSaveable(stateSaver = entriesSaver) { mutableStateOf(original?.decisions.orEmpty()) }
    var selected by rememberSaveable(stateSaver = listSaver<List<String>, String>({ it }, { it })) {
        mutableStateOf(emptyList())
    }
    var reviewDay by rememberSaveable { mutableStateOf(original?.reviewDate?.toEpochDay()) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<DecisionNoteSaveStatus?>(null) }
    val reviewTitle = stringResource(R.string.decision_review_task, title.trim())
    val reviewDate = reviewDay?.let(LocalDate::ofEpochDay)
    val selectedCount = entries.count { it.id in selected && it.text.isNotBlank() }
    val today = LocalDate.now()

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(if (meeting) R.string.meeting_note else R.string.decision_note)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (source == null) {
                    DecisionField(title, { title = it }, R.string.decision_note_title, !saving)
                } else {
                    Text(source.title, style = MaterialTheme.typography.titleMedium)
                }
                if (meeting) {
                    DecisionField(agenda, { agenda = it }, R.string.decision_agenda, !saving)
                } else {
                    DecisionField(options, { options = it }, R.string.decision_options, !saving)
                    DecisionField(rationale, { rationale = it }, R.string.decision_rationale, !saving)
                    TextButton(onClick = { pickingDate = true }, enabled = !saving) {
                        Text(reviewDate?.let { stringResource(R.string.decision_review_on, it.format(reviewDateFormat)) }
                            ?: stringResource(R.string.decision_pick_review_date))
                    }
                    if (reviewDate != null) {
                        TextButton(onClick = { reviewDay = null }, enabled = !saving) {
                            Text(stringResource(R.string.decision_clear_review_date))
                        }
                    }
                }
                entries.forEach { entry ->
                    key(entry.id) {
                        DecisionField(entry.text, { text ->
                            entries = entries.map { if (it.id == entry.id) it.copy(text = text) else it }
                        }, R.string.decision_text, !saving)
                        DecisionField(entry.responsible, { name ->
                            entries = entries.map { if (it.id == entry.id) it.copy(responsible = name) else it }
                        }, R.string.decision_responsible, !saving)
                        val task = entry.taskId?.let { id -> linkedTasks.find { it.id == id } }
                        if (task != null) {
                            TextButton(onClick = { onOpenTask(task) }, enabled = !saving) {
                                Text(stringResource(R.string.decision_open_linked_task, task.title))
                            }
                        } else if (entry.taskId != null) {
                            Text(stringResource(R.string.decision_linked_task_unavailable))
                        } else {
                            val enabled = !saving && entry.text.isNotBlank()
                            val checked = entry.id in selected
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                                    value = checked,
                                    enabled = enabled,
                                    role = Role.Checkbox,
                                    onValueChange = { select ->
                                        selected = if (select) selected + entry.id else selected - entry.id
                                    },
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
                                Text(stringResource(R.string.decision_convert))
                            }
                        }
                        TextButton(onClick = {
                            entries = entries.filterNot { it.id == entry.id }
                            selected = selected - entry.id
                        }, enabled = !saving) { Text(stringResource(R.string.decision_remove)) }
                    }
                }
                TextButton(onClick = {
                    entries = entries + DecisionEntry(UUID.randomUUID().toString(), "")
                }, enabled = !saving) { Text(stringResource(R.string.decision_add)) }
                status?.let {
                    Text(
                        stringResource(
                            if (it == DecisionNoteSaveStatus.CONFLICT) R.string.decision_conflict
                            else R.string.decision_save_failed,
                        ),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && title.isNotBlank() && entries.all { it.text.isNotBlank() } &&
                    status != DecisionNoteSaveStatus.CONFLICT,
                onClick = {
                    if (saving) return@TextButton
                    saving = true
                    status = null
                    onSave(
                        SaveDecisionNoteRequest(
                            sourceId = source?.id,
                            projectId = projectId,
                            title = title,
                            expected = original,
                            note = DecisionNote(agenda, options, rationale, entries, reviewDate),
                            selectedDecisionIds = selected.toSet(),
                            reviewTitle = reviewTitle,
                            creationId = creationId.takeIf { source == null },
                        ),
                    ) { result ->
                        saving = false
                        if (result == DecisionNoteSaveStatus.SAVED) onDismiss() else status = result
                    }
                },
            ) {
                Text(if (selectedCount == 0) stringResource(R.string.save)
                    else stringResource(R.string.decision_save_and_create, selectedCount))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text(stringResource(R.string.cancel)) }
        },
    )

    if (pickingDate) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = (reviewDay ?: today.toEpochDay()) * MILLIS_PER_DAY,
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                val day = picker.selectedDateMillis?.div(MILLIS_PER_DAY)
                TextButton(
                    enabled = day != null && day >= today.toEpochDay(),
                    onClick = {
                        reviewDay = day
                        pickingDate = false
                    },
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingDate = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state = picker) }
    }
}

@Composable
private fun DecisionField(value: String, onChange: (String) -> Unit, label: Int, enabled: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
}
