package com.example.lifeos.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.lifeos.ui.notes.NoteBacklinks
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.lifeos.R
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.ui.attachment.LinkedAttachmentRows
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.annualSpecialDays
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.ContactsMergeCandidate
import com.example.lifeos.ui.components.EmptyState
import com.example.lifeos.ui.catalog.CatalogUserAction

@Composable
fun PeopleScreen(
    people: List<Person>,
    linkedTasksByPersonId: Map<Long, List<Task>>,
    lastImportBatchId: String?,
    mergeCandidates: List<ContactsMergeCandidate>,
    onBack: () -> Unit,
    onUpsertPerson: (Person) -> Unit,
    onArchivePerson: (Long) -> Unit,
    onMarkContacted: (Long) -> Unit,
    onPersonHistoryAction: (CatalogUserAction) -> Unit,
    onCompleteCommitment: (Long) -> Unit,
    onImportContacts: () -> Unit,
    onUndoContactsImport: (String) -> Unit,
    onMergePeople: (keepId: Long, discardId: Long) -> Unit,
    onDismissMergeCandidates: () -> Unit,
    onOpenTask: (Task) -> Unit,
    modifier: Modifier = Modifier,
    initialRecordId: Long? = null,
    linkedNotes: (Long) -> List<Task> = { emptyList() },
    linkedAttachments: (Long) -> List<Attachment> = { emptyList() },
    onOpenNote: (Task) -> Unit = onOpenTask,
    topicHistory: (@Composable (Long, (Task) -> Unit) -> Unit)? = null,
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<Person?>(null) }
    var isAdding by remember { mutableStateOf(value = false) }
    var detailPersonId by rememberSaveable { mutableStateOf(initialRecordId) }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        // İzin yoksa use case null döner → ContactsPermissionNeeded snackbar
        onImportContacts()
    }

    fun requestImportContacts() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onImportContacts()
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.people_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (!lastImportBatchId.isNullOrBlank()) {
                        IconButton(onClick = { onUndoContactsImport(lastImportBatchId) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.undo_contacts_import),
                            )
                        }
                    }
                    IconButton(onClick = { requestImportContacts() }) {
                        Icon(
                            imageVector = Icons.Default.ContactPage,
                            contentDescription = stringResource(R.string.import_contacts_cd),
                        )
                    }
                    IconButton(onClick = { isAdding = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.add_person_cd),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        if (people.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(
                        title = stringResource(R.string.people_empty),
                        subtitle = stringResource(R.string.people_empty_hint),
                        icon = Icons.Outlined.PeopleOutline,
                    )
                    if (!lastImportBatchId.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(onClick = { onUndoContactsImport(lastImportBatchId) }) {
                            Text(stringResource(R.string.undo_contacts_import))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!lastImportBatchId.isNullOrBlank()) {
                    item(key = "undo_import") {
                        TextButton(onClick = { onUndoContactsImport(lastImportBatchId) }) {
                            Text(stringResource(R.string.undo_contacts_import))
                        }
                    }
                }
                items(people, key = Person::id) { person ->
                    PersonRow(
                        person = person,
                        onClick = { detailPersonId = person.id },
                        onEdit = { editing = person },
                        onArchive = { onArchivePerson(person.id) },
                    ) { onMarkContacted(person.id) }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (isAdding) {
        UpsertPersonDialog(
            initial = null,
            onDismiss = { isAdding = false },
        ) { draft ->
            onUpsertPerson(draft)
            isAdding = false
        }
    }
    editing?.let { person ->
        UpsertPersonDialog(
            initial = person,
            onDismiss = { editing = null },
        ) { draft ->
            onUpsertPerson(draft)
            editing = null
        }
    }
    detailPersonId?.takeIf { editing == null }?.let { personId ->
        val person = people.find { it.id == personId }
        if (person != null) {
            val records = linkedTasksByPersonId[personId].orEmpty()
            val linked = records.filter { it.personCommitment == null && !it.isArchived && !it.isCompleted }
            LinkedItemsDialog(
                title = person.displayName,
                emptyLabel = stringResource(R.string.person_linked_tasks_empty),
                tasks = linked,
                historyContent = {
                    PersonHistory(
                        person = person,
                        commitments = records.filter { it.personCommitment != null && !it.isArchived },
                        onAction = onPersonHistoryAction,
                        onComplete = onCompleteCommitment,
                        onOpenTask = {
                            detailPersonId = null
                            onOpenTask(it)
                        },
                    )
                    PersonDetails(person, onEdit = { editing = person })
                    topicHistory?.invoke(personId) {
                        detailPersonId = null
                        onOpenNote(it)
                    }
                },
                notes = linkedNotes(personId),
                attachments = linkedAttachments(personId),
                onOpenNote = {
                    detailPersonId = null
                    onOpenNote(it)
                },
                onDismiss = {
                    if (initialRecordId != null) onBack() else detailPersonId = null
                },
                onOpenTask = {
                    detailPersonId = null
                    onOpenTask(it)
                },
            )
        }
    }
    mergeCandidates.firstOrNull()?.let { candidate ->
        MergePeopleDialog(
            candidate = candidate,
            onKeepExisting = {
                onMergePeople(candidate.existingPersonId, candidate.importedPersonId)
            },
            onKeepImported = {
                onMergePeople(candidate.importedPersonId, candidate.existingPersonId)
            },
            onDismiss = onDismissMergeCandidates,
        )
    }
}

@Composable
private fun MergePeopleDialog(
    candidate: ContactsMergeCandidate,
    onKeepExisting: () -> Unit,
    onKeepImported: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.merge_people_title)) },
        text = {
            Text(stringResource(R.string.merge_people_message, candidate.displayName))
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onKeepExisting) {
                    Text(stringResource(R.string.merge_keep_existing))
                }
                TextButton(onClick = onKeepImported) {
                    Text(stringResource(R.string.merge_keep_imported))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.merge_skip))
            }
        },
    )
}

@Composable
private fun PersonRow(
    person: Person,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onMarkContacted: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = person.displayName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    person.relationLabel?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.edit),
                    )
                }
                IconButton(onClick = onArchive) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = stringResource(R.string.person_archive),
                    )
                }
            }
            TextButton(onClick = onMarkContacted) {
                Text(stringResource(R.string.person_mark_contacted))
            }
        }
    }
}

@Composable
private fun UpsertPersonDialog(
    initial: Person?,
    onDismiss: () -> Unit,
    onConfirm: (Person) -> Unit,
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.displayName.orEmpty()) }
    var relation by remember(initial?.id) { mutableStateOf(initial?.relationLabel.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var everyDays by remember(initial?.id) {
        mutableStateOf(initial?.preferredContactEveryDays?.toString().orEmpty())
    }
    val initialDays = remember(initial) { initial?.annualSpecialDays().orEmpty() }
    var specialDays by remember(initial) { mutableStateOf(initialDays) }
    var gifts by remember(initial) { mutableStateOf(initial?.privateGiftIdeas.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.add_person_title else R.string.edit_person_title,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.person_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text(stringResource(R.string.person_relation_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = everyDays,
                    onValueChange = { everyDays = it.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.person_contact_every_days_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.person_notes_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                PersonDetailsFields(
                    specialDays = specialDays,
                    gifts = gifts,
                    onSpecialDaysChange = { specialDays = it },
                    onGiftsChange = { gifts = it },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) return@Button
                    onConfirm(
                        (initial ?: Person(displayName = trimmed)).copy(
                            displayName = trimmed,
                            birthday = initial?.birthday?.takeIf { specialDays == initialDays },
                            specialDays = if (specialDays == initialDays) initial?.specialDays.orEmpty() else specialDays,
                            privateGiftIdeas = gifts,
                            relationLabel = relation.trim().takeIf { it.isNotEmpty() },
                            notes = notes.trim().takeIf { it.isNotEmpty() },
                            preferredContactEveryDays = everyDays.toIntOrNull()?.takeIf { it > 0 },
                        ),
                    )
                },
                enabled = name.isNotBlank(),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
internal fun LinkedItemsDialog(
    title: String,
    emptyLabel: String,
    tasks: List<Task>,
    onDismiss: () -> Unit,
    onOpenTask: (Task) -> Unit,
    sectionLabelRes: Int = R.string.person_linked_tasks,
    notes: List<Task> = emptyList(),
    attachments: List<Attachment> = emptyList(),
    onOpenNote: (Task) -> Unit = onOpenTask,
    historyContent: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                historyContent?.invoke()
                NoteBacklinks(notes, onOpenNote)
                LinkedAttachmentRows(attachments)
                Text(
                    text = stringResource(sectionLabelRes),
                    style = MaterialTheme.typography.labelLarge,
                )
                if (tasks.isEmpty()) {
                    Text(
                        text = emptyLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    tasks.forEach { task ->
                        Text(
                            text = task.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTask(task) }
                                .padding(vertical = 4.dp),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ok))
            }
        },
    )
}
