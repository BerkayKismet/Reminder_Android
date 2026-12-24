package com.example.lifeos.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonCommitmentKind
import com.example.lifeos.domain.model.PersonContact
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.catalog.CatalogUserAction
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val historyDateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr-TR"))

@Composable
internal fun PersonHistory(
    person: Person,
    commitments: List<Task>,
    onAction: (CatalogUserAction) -> Unit,
    onComplete: (Long) -> Unit,
    onOpenTask: (Task) -> Unit,
) {
    var editor by rememberSaveable(person.id) { mutableStateOf<String?>(null) }
    Text(stringResource(R.string.person_contact_history), style = MaterialTheme.typography.titleSmall)
    val interval = person.preferredContactEveryDays?.takeIf { it > 0 }
    val suggestedDate = person.latestContactDate?.let { last -> interval?.let { last.plusDays(it.toLong()) } }
    if (suggestedDate != null) {
        Text(stringResource(R.string.person_next_contact, suggestedDate.format(historyDateFormat)))
    } else if (interval != null) {
        Text(stringResource(R.string.person_contact_due_now))
    }
    TextButton(onClick = { editor = "contact" }) { Text(stringResource(R.string.person_record_contact)) }

    person.contactHistory.sortedByDescending(PersonContact::date).forEach { contact ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(contact.date.format(historyDateFormat))
                if (contact.note.isNotEmpty()) Text(contact.note, style = MaterialTheme.typography.bodySmall)
            }
            val undoLabel = stringResource(R.string.person_undo_contact, contact.date.format(historyDateFormat))
            TextButton(
                modifier = Modifier.semantics { contentDescription = undoLabel },
                onClick = { onAction(CatalogUserAction.UndoPersonContact(person.id, contact.id)) },
            ) {
                Text(stringResource(R.string.undo))
            }
        }
    }
    person.lastContactAt?.let {
        Text(stringResource(R.string.person_previous_contact, it.format(historyDateFormat)))
    }

    Text(stringResource(R.string.person_commitments), style = MaterialTheme.typography.titleSmall)
    TextButton(onClick = { editor = "commitment" }) { Text(stringResource(R.string.person_add_commitment)) }
    commitments.sortedWith(compareByDescending<Task> { it.date }.thenByDescending { it.createdAt }).forEach { task ->
        val kind = task.personCommitment ?: return@forEach
        Column {
            TextButton(onClick = { onOpenTask(task) }) { Text(task.title) }
            val kindLabel = stringResource(kind.label)
            Text(
                task.date?.let { stringResource(R.string.person_commitment_date, kindLabel, it.format(historyDateFormat)) }
                    ?: kindLabel,
                style = MaterialTheme.typography.bodySmall,
            )
            if (task.isCompleted) {
                Text(stringResource(if (kind == PersonCommitmentKind.PROMISE) R.string.person_promise_done else R.string.person_loan_returned))
            } else {
                TextButton(onClick = { onComplete(task.id) }) {
                    Text(stringResource(if (kind == PersonCommitmentKind.PROMISE) R.string.person_fulfil_promise else R.string.person_return_loan))
                }
            }
        }
    }

    editor?.let { mode ->
        val contact = mode == "contact"
        PersonHistoryEditor(
            isContact = contact,
            onDismiss = { editor = null },
            onSave = { kind, date, text, result ->
                val onResult: (Boolean) -> Unit = { saved ->
                    if (saved) editor = null
                    result(saved)
                }
                if (contact) {
                    onAction(CatalogUserAction.RecordPersonContact(person.id, date, text, onResult))
                } else {
                    onAction(CatalogUserAction.CreatePersonCommitment(person.id, kind, text, date, onResult))
                }
            },
        )
    }
}

@Composable
private fun PersonHistoryEditor(
    isContact: Boolean,
    onDismiss: () -> Unit,
    onSave: (PersonCommitmentKind, LocalDate, String, (Boolean) -> Unit) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var kind by rememberSaveable { mutableStateOf(PersonCommitmentKind.PROMISE) }
    var picker by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val dateValid = !isContact || !date.isAfter(LocalDate.now())

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(if (isContact) R.string.person_record_contact else R.string.person_add_commitment)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!isContact) {
                    Column(Modifier.selectableGroup()) {
                        PersonCommitmentKind.entries.forEach { option ->
                            Row(
                                modifier = Modifier.fillMaxWidth().selectable(
                                    selected = kind == option,
                                    enabled = !saving,
                                    role = Role.RadioButton,
                                    onClick = { kind = option },
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = kind == option, onClick = null, enabled = !saving)
                                Text(stringResource(option.label))
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    enabled = !saving,
                    label = {
                        val label = when {
                            isContact -> R.string.person_contact_note
                            kind == PersonCommitmentKind.PROMISE -> R.string.person_promise_label
                            else -> R.string.person_loan_item
                        }
                        Text(stringResource(label))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                val dateLabel = when {
                    isContact -> R.string.person_contact_date
                    kind == PersonCommitmentKind.PROMISE -> R.string.person_promise_date
                    else -> R.string.person_return_date
                }
                TextButton(enabled = !saving, onClick = { picker = true }) {
                    Text(stringResource(dateLabel, date.format(historyDateFormat)))
                }
                if (!dateValid || failed) {
                    Text(
                        text = stringResource(if (!dateValid) R.string.person_contact_future else R.string.person_history_save_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving && dateValid && (isContact || text.isNotBlank()),
                onClick = {
                    saving = true
                    failed = false
                    onSave(kind, date, text) { saved ->
                        saving = false
                        failed = !saved
                    }
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
    if (picker) {
        PlanAvailabilityDatePicker(
            date = date,
            onDateChange = {
                date = it
                picker = false
            },
            onClose = { picker = false },
        )
    }
}

@get:StringRes
private val PersonCommitmentKind.label: Int
    get() = when (this) {
        PersonCommitmentKind.PROMISE -> R.string.person_promise
        PersonCommitmentKind.BORROWED -> R.string.person_borrowed
        PersonCommitmentKind.LENT -> R.string.person_lent
    }
