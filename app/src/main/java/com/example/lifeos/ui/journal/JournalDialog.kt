package com.example.lifeos.ui.journal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.JournalArchiveRules
import com.example.lifeos.domain.model.RecordText
import com.example.lifeos.ui.components.TextHistoryButton
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
internal fun JournalDialog(
    state: JournalEditorUiState,
    onAction: (JournalUserAction) -> Unit,
    onExportMarkdown: () -> Unit,
) {
    if (!state.visible) return
    when {
        state.editingTemplate -> JournalTemplateDialog(state, onAction)
        state.showArchive -> JournalArchiveDialog(state, onAction, onExportMarkdown)
        else -> JournalEntryDialog(state, onAction)
    }
}

@Composable
private fun JournalEntryDialog(state: JournalEditorUiState, onAction: (JournalUserAction) -> Unit) {
    val date = state.entryDate
    val close = { onAction(JournalUserAction.Hide) }
    AlertDialog(
        onDismissRequest = close,
        title = {
            Text(
                if (date == null) stringResource(R.string.journal_title)
                else stringResource(R.string.journal_dated_title, date.format(JournalArchiveRules.displayDate)),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                JournalOperationStatus(state)
                if (state.draftRestored) Text(stringResource(R.string.draft_restored_hint))
                if (date != null) {
                    OutlinedTextField(
                        value = state.body,
                        onValueChange = { onAction(JournalUserAction.BodyChanged(it)) },
                        enabled = !state.busy,
                        label = { Text(stringResource(R.string.journal_body_label)) },
                        placeholder = { Text(stringResource(R.string.journal_blank_page)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 8,
                    )
                    if (!state.busy) {
                        TextHistoryButton(
                            saved = RecordText(state.savedBody),
                            revisions = state.textRevisions,
                            canApply = !state.hasChanges,
                            onApply = { onAction(JournalUserAction.BodyChanged(it.body)) },
                        )
                    }
                    if (JournalArchiveRules.canUseTemplate(state.entryId, state.body) && state.questions.isNotBlank()) {
                        TextButton(enabled = !state.busy, onClick = { onAction(JournalUserAction.UseTemplate) }) {
                            Text(stringResource(R.string.journal_use_template))
                        }
                    }
                    TextButton(enabled = !state.busy, onClick = { onAction(JournalUserAction.EditTemplate) }) {
                        Text(stringResource(R.string.journal_edit_template))
                    }
                    TextButton(
                        enabled = !state.busy && !state.hasChanges,
                        onClick = { onAction(JournalUserAction.OpenArchive) },
                    ) { Text(stringResource(R.string.journal_archive)) }
                }
            }
        },
        confirmButton = {
            if (date != null) {
                Button(
                    enabled = !state.busy && state.body.isNotBlank(),
                    onClick = { onAction(JournalUserAction.Save) },
                ) { Text(stringResource(R.string.save)) }
            } else if (state.failed) {
                TextButton(onClick = { onAction(JournalUserAction.Show) }) {
                    Text(stringResource(R.string.journal_retry))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !state.busy, onClick = close) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun JournalArchiveDialog(
    state: JournalEditorUiState,
    onAction: (JournalUserAction) -> Unit,
    onExportMarkdown: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val results = remember(state.entries, query) { JournalArchiveRules.search(state.entries, query) }
    if (showPicker) {
        JournalDatePicker(
            initialDate = state.entryDate ?: LocalDate.now(),
            onDismiss = { showPicker = false },
            onSelect = {
                showPicker = false
                onAction(JournalUserAction.OpenDate(it))
            },
        )
        return
    }
    AlertDialog(
        onDismissRequest = { onAction(JournalUserAction.Hide) },
        title = { Text(stringResource(R.string.journal_archive)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.journal_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                JournalOperationStatus(state)
                if (state.failed) {
                    TextButton(onClick = { onAction(JournalUserAction.OpenArchive) }) {
                        Text(stringResource(R.string.journal_retry))
                    }
                }
                if (!state.busy && !state.failed && results.isEmpty()) {
                    Text(stringResource(if (query.isBlank()) R.string.journal_archive_empty else R.string.journal_no_results))
                }
                TextButton(enabled = !state.busy, onClick = onExportMarkdown) {
                    Text(stringResource(R.string.notes_export_title))
                }
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(results, key = { it.id }) { entry ->
                        ListItem(
                            supportingContent = { Text(entry.body, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.clickable(enabled = !state.busy) {
                                onAction(JournalUserAction.OpenDate(entry.entryDate))
                            },
                        ) {
                            Text(entry.entryDate.format(JournalArchiveRules.displayDate))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !state.busy, onClick = { showPicker = true }) {
                Text(stringResource(R.string.journal_pick_date))
            }
        },
        dismissButton = {
            TextButton(enabled = !state.busy, onClick = { onAction(JournalUserAction.Hide) }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JournalDatePicker(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val today = LocalDate.now()
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = minOf(initialDate, today).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                Instant.ofEpochMilli(utcTimeMillis).atOffset(ZoneOffset.UTC).toLocalDate() <= today

            override fun isSelectableYear(year: Int): Boolean = year <= today.year
        },
    )
    val date = picker.selectedDateMillis?.let { Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate() }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(enabled = date != null && date <= today, onClick = { date?.let(onSelect) }) {
                Text(stringResource(R.string.journal_open_day))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) { DatePicker(state = picker) }
}

@Composable
private fun JournalTemplateDialog(state: JournalEditorUiState, onAction: (JournalUserAction) -> Unit) {
    var questions by rememberSaveable { mutableStateOf(state.questions) }
    val close = { onAction(JournalUserAction.CloseTemplate) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.journal_edit_template)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                JournalOperationStatus(state)
                OutlinedTextField(
                    value = questions,
                    onValueChange = { questions = it },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = { Text(stringResource(R.string.journal_template_help)) },
                    label = { Text(stringResource(R.string.journal_questions)) },
                    minLines = 4,
                    maxLines = 8,
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !state.busy,
                onClick = { onAction(JournalUserAction.SaveTemplate(questions.trim())) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(enabled = !state.busy, onClick = close) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun JournalOperationStatus(state: JournalEditorUiState) {
    if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (state.failed) {
        Text(stringResource(R.string.journal_operation_failed), color = MaterialTheme.colorScheme.error)
    }
}
