package com.example.lifeos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.R
import com.example.lifeos.domain.SharedListActivityComposer
import com.example.lifeos.domain.model.FamilyBoardItem
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.FamilyBoard
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListActivity
import com.example.lifeos.domain.model.SharedListMembership
import com.example.lifeos.domain.model.SharedListTemplate
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.components.BackupStatusLabels
import com.example.lifeos.ui.components.EmptyState
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun SharedListsScreen(
    packageViewModel: SharedListPackageViewModel,
    sharedLists: List<SharedList>,
    linkedTasksBySharedListId: Map<Long, List<Task>>,
    familyBoard: FamilyBoard,
    onBack: () -> Unit,
    onCreateList: (String, SharedListTemplate) -> Unit,
    onJoinByCode: (String) -> Unit,
    onArchiveList: (Long) -> Unit,
    onRenewInvite: (Long) -> Unit,
    onOpenTask: (Task) -> Unit,
    onShoppingComplete: (Long, Boolean) -> Unit,
    onCompleteBy: (Long, String) -> Unit,
    onSetCompletionMember: (Long, String) -> Unit,
    modifier: Modifier = Modifier,
    syncOptInEnabled: Boolean = false,
    lastG1SyncAtEpochMillis: Long? = null,
) {
    var showCreate by remember { mutableStateOf(value = false) }
    var showJoin by remember { mutableStateOf(value = false) }
    var accessListId by rememberSaveable { mutableStateOf<Long?>(null) }
    var calendarListId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailListId by remember { mutableStateOf<Long?>(null) }
    var shoppingListId by rememberSaveable { mutableStateOf<Long?>(null) }
    var assignmentTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var memberFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var completionTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            today = LocalDate.now()
            delay(60_000)
        }
    }
    val activeMembers = remember(sharedLists, linkedTasksBySharedListId) {
        sharedLists.filterNot { it.isArchived }.associate { list ->
            list.id to linkedTasksBySharedListId[list.id].orEmpty()
                .filter { SharedListPackage.isShareableTask(it) }
                .flatMap { it.sharedAssignment?.members.orEmpty() }
                .distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
        }
    }
    val members = remember(activeMembers) {
        activeMembers.values.flatten().distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
    }
    val board = remember(familyBoard, memberFilter, today, sharedLists, linkedTasksBySharedListId) {
        memberFilter?.let {
            SharedListActivityComposer.compose(sharedLists, linkedTasksBySharedListId, assignee = it, date = today)
        } ?: familyBoard
    }
    val editingAssignment = familyBoard.openItems.firstOrNull { it.task.id == assignmentTaskId }
    val transfer by packageViewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val openPackage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { packageViewModel.open(it.toString()) }
    }
    val savePackage = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { packageViewModel.save(it.toString()) }
    }
    LaunchedEffect(transfer.preview, transfer.message, editingAssignment, shoppingListId) {
        val message = transfer.message
        if (transfer.preview == null && editingAssignment == null && shoppingListId == null && message != null) {
            snackbar.showSnackbar(resources.getString(message))
            packageViewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.shared_lists_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { openPackage.launch(arrayOf("application/json", "application/octet-stream")) },
                        enabled = !transfer.busy,
                    ) {
                        Icon(Icons.Default.FolderOpen, stringResource(R.string.shared_list_package_open))
                    }
                    IconButton(onClick = { showJoin = true }) {
                        Icon(
                            imageVector = Icons.Default.GroupAdd,
                            contentDescription = stringResource(R.string.join_shared_list_cd),
                        )
                    }
                    IconButton(onClick = { showCreate = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.add_shared_list_cd),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        if (
            sharedLists.isEmpty() &&
            familyBoard.openItems.isEmpty() &&
            familyBoard.recentCompleted.isEmpty()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FamilyBoardSection(
                    familyBoard = board,
                    today = today,
                    members = members,
                    memberFilter = memberFilter,
                    onFilter = { memberFilter = it },
                    onAssign = {
                        packageViewModel.clearMessage()
                        assignmentTaskId = it.task.id
                    },
                    syncOptInEnabled = syncOptInEnabled,
                    lastG1SyncAtEpochMillis = lastG1SyncAtEpochMillis,
                    onOpenTask = onOpenTask,
                    onRecordDoer = { completionTaskId = it.task.id },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(R.string.shared_lists_empty),
                        subtitle = stringResource(R.string.shared_lists_empty_hint),
                        icon = Icons.Outlined.Groups,
                    )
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
                item(key = "family_board") {
                    FamilyBoardSection(
                        familyBoard = board,
                        today = today,
                        members = members,
                        memberFilter = memberFilter,
                        onFilter = { memberFilter = it },
                        onAssign = {
                            packageViewModel.clearMessage()
                            assignmentTaskId = it.task.id
                        },
                        syncOptInEnabled = syncOptInEnabled,
                        lastG1SyncAtEpochMillis = lastG1SyncAtEpochMillis,
                        onOpenTask = onOpenTask,
                        onRecordDoer = { completionTaskId = it.task.id },
                    )
                }
                items(sharedLists, key = SharedList::id) { list ->
                    val activity = familyBoard.listActivities.firstOrNull { activity ->
                        activity.sharedListId == list.id
                    }
                    SharedListRow(
                        list = list,
                        activity = activity,
                        onOpen = { detailListId = list.id },
                        onShopping = {
                            packageViewModel.clearMessage()
                            shoppingListId = list.id
                        },
                        onShare = { packageViewModel.prepare(list.id) },
                        onCalendar = { calendarListId = list.id },
                        shareEnabled = !transfer.busy,
                        onArchive = { onArchiveList(list.id) },
                        onManageAccess = { accessListId = list.id },
                        onRenewInvite = { onRenewInvite(list.id) },
                    )
                }
            }
        }
    }

    sharedLists.firstOrNull {
        it.id == calendarListId && !it.isArchived && !it.sharingPaused && it.sharingId != null
    }?.let { list ->
        key(list.id, list.sharingId) {
            FamilyCalendarDialog(list = list, onDismiss = { calendarListId = null })
        }
    }

    (familyBoard.openItems + familyBoard.recentCompleted)
        .firstOrNull { it.task.id == completionTaskId }
        ?.let { item ->
            val knownMembers = linkedTasksBySharedListId[item.sharedList.id].orEmpty()
                .filter { SharedListPackage.isShareableTask(it) }
                .flatMap { it.sharedAssignment?.members.orEmpty() + listOfNotNull(it.sharedCompletion?.by) }
                .distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
            SharedCompletionDialog(
                taskTitle = item.task.title,
                initialMember = item.task.sharedCompletion?.by
                    ?: item.task.sharedAssignment?.assigneeOn(today).orEmpty(),
                knownMembers = knownMembers,
                onDismiss = { completionTaskId = null },
                onConfirm = { member ->
                    completionTaskId = null
                    if (item.task.isCompleted) onSetCompletionMember(item.task.id, member)
                    else onCompleteBy(item.task.id, member)
                },
            )
        }

    editingAssignment?.let { item ->
        FamilyAssignmentDialog(
            item = item,
            today = today,
            knownMembers = activeMembers[item.sharedList.id].orEmpty(),
            busy = transfer.busy,
            message = transfer.message,
            onDismiss = {
                assignmentTaskId = null
                packageViewModel.clearMessage()
            },
            onSave = { assignment ->
                packageViewModel.updateAssignment(item.sharedList.id, item.task.id, item.task.sharedAssignment, assignment) {
                    assignmentTaskId = null
                }
            },
        )
    }

    transfer.preview?.let { preview ->
        SharedListPackageDialog(
            preview = preview,
            busy = transfer.busy,
            message = transfer.message,
            onDismiss = packageViewModel::dismiss,
            onChoose = packageViewModel::choose,
            onConfirm = {
                if (preview.export == null) packageViewModel.add()
                else savePackage.launch("lifeos-liste-${preview.snapshot.packageId}.json")
            },
        )
    }

    if (showCreate) {
        CreateSharedListDialog(
            onDismiss = { showCreate = false },
        ) { name, template ->
            onCreateList(name, template)
            showCreate = false
        }
    }
    if (showJoin) {
        JoinSharedListDialog(
            onDismiss = { showJoin = false },
        ) { code ->
            onJoinByCode(code)
            showJoin = false
        }
    }
    sharedLists.firstOrNull { it.id == accessListId && it.membership == SharedListMembership.OWNER }
        ?.let { list ->
            SharedListAccessDialog(
                list = list,
                onDismiss = { accessListId = null },
                onConfirm = {
                    accessListId = null
                    if (list.sharingPaused) packageViewModel.resumeSharing(list.id)
                    else packageViewModel.pauseSharing(list.id)
                },
            )
        }
    sharedLists.firstOrNull { it.id == shoppingListId }?.let { list ->
        key(list.id) {
            ShoppingListDialog(
                list = list,
                linkedTasks = linkedTasksBySharedListId[list.id].orEmpty(),
                state = transfer,
                viewModel = packageViewModel,
                onComplete = onShoppingComplete,
                onCreated = { shoppingListId = it },
                onClose = {
                    packageViewModel.clearMessage()
                    shoppingListId = null
                },
            )
        }
    }
    detailListId?.let { id ->
        val list = sharedLists.find { it.id == id }
        if (list != null) {
            LinkedItemsDialog(
                title = list.displayName,
                emptyLabel = stringResource(R.string.shared_list_linked_tasks_empty),
                tasks = linkedTasksBySharedListId[id].orEmpty(),
                onDismiss = { detailListId = null },
                onOpenTask = {
                    detailListId = null
                    onOpenTask(it)
                },
                sectionLabelRes = R.string.shared_list_linked_tasks,
            )
        } else {
            detailListId = null
        }
    }
}

@Composable
private fun FamilyBoardSection(
    familyBoard: FamilyBoard,
    today: LocalDate,
    members: List<String>,
    memberFilter: String?,
    onFilter: (String?) -> Unit,
    onAssign: (FamilyBoardItem) -> Unit,
    syncOptInEnabled: Boolean,
    lastG1SyncAtEpochMillis: Long?,
    onOpenTask: (Task) -> Unit,
    onRecordDoer: (FamilyBoardItem) -> Unit,
) {
    val syncStatusText = when {
        !syncOptInEnabled -> stringResource(R.string.family_board_sync_off)
        (lastG1SyncAtEpochMillis == null) || (lastG1SyncAtEpochMillis <= 0L) ->
            stringResource(R.string.family_board_last_sync_never)
        else -> stringResource(
            R.string.family_board_last_sync,
            BackupStatusLabels.formatBackupDate(lastG1SyncAtEpochMillis),
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.family_board_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = stringResource(R.string.family_board_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = syncStatusText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.family_board_sync_tip),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (members.isNotEmpty()) {
            FamilyMemberMenu(
                stringResource(R.string.family_assignment_filter, memberFilter ?: stringResource(R.string.family_assignment_all)),
                members,
                onSelect = onFilter,
            )
        }
        if (memberFilter != null) {
            TextButton(onClick = { onFilter(null) }) { Text(stringResource(R.string.family_assignment_all)) }
        }
        if (memberFilter == null && familyBoard.openItems.isEmpty() && familyBoard.recentCompleted.isEmpty()) {
            Text(
                text = stringResource(R.string.shared_lists_refresh_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.family_board_open_section),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (familyBoard.openItems.isEmpty()) {
            Text(
                text = stringResource(R.string.family_board_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            familyBoard.openItems.forEach { item ->
                FamilyBoardTask(item, today, onOpenTask, onAssign, onRecordDoer)
            }
        }
        Text(
            text = stringResource(R.string.family_board_recent_section),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (familyBoard.recentCompleted.isEmpty()) {
            Text(
                text = stringResource(R.string.family_board_recent_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            familyBoard.recentCompleted.forEach { item ->
                FamilyBoardTask(item, today, onOpenTask, onAssign = null, onRecordDoer)
            }
        }
    }
}

@Composable
private fun FamilyBoardTask(
    item: FamilyBoardItem,
    today: LocalDate,
    onOpenTask: (Task) -> Unit,
    onAssign: ((FamilyBoardItem) -> Unit)?,
    onRecordDoer: (FamilyBoardItem) -> Unit,
) {
    val task = item.task
    val assignment = task.sharedAssignment
    Column {
        Text(
            stringResource(R.string.family_board_item, task.title, item.sharedList.displayName),
            modifier = Modifier.fillMaxWidth().clickable { onOpenTask(task) }.padding(vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
        val member = assignment?.assigneeOn(today)
        Text(
            if (member == null) stringResource(R.string.family_assignment_none)
            else stringResource(R.string.family_assignment_member, member),
            style = MaterialTheme.typography.bodySmall,
        )
        if (assignment?.startWeek != null && !task.isCompleted) {
            Text(
                stringResource(R.string.family_assignment_next, assignment.assigneeOn(today.plusWeeks(1))),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        task.sharedRowReceivedAt?.let { receivedAt ->
            Text(
                stringResource(R.string.family_assignment_received, BackupStatusLabels.formatBackupDate(receivedAt)),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (task.isCompleted) {
            Text(completionLabel(task), style = MaterialTheme.typography.bodySmall)
        }
        FlowRow {
            TextButton(onClick = { onRecordDoer(item) }) {
                Text(
                    stringResource(
                        when {
                            !task.isCompleted -> R.string.shared_completion_done
                            task.sharedCompletion?.by == null -> R.string.shared_completion_add_member
                            else -> R.string.shared_completion_edit_member
                        },
                    ),
                )
            }
            if (onAssign != null) {
                TextButton(onClick = { onAssign(item) }) { Text(stringResource(R.string.family_assignment_edit)) }
            }
        }
    }
}

@Composable
private fun completionLabel(task: Task): String {
    val completion = task.sharedCompletion ?: return stringResource(R.string.shared_completion_unknown)
    return stringResource(
        R.string.shared_completion_by,
        completion.by ?: stringResource(R.string.shared_completion_unknown),
        BackupStatusLabels.formatBackupDate(completion.at),
    )
}

@Composable
private fun SharedListRow(
    list: SharedList,
    activity: SharedListActivity?,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onShopping: () -> Unit,
    onCalendar: () -> Unit,
    shareEnabled: Boolean,
    onArchive: () -> Unit,
    onManageAccess: () -> Unit,
    onRenewInvite: () -> Unit,
) {
    val membershipLabel = when (list.membership) {
        SharedListMembership.OWNER -> stringResource(R.string.shared_list_membership_owner)
        SharedListMembership.MEMBER -> stringResource(R.string.shared_list_membership_member)
    }
    val inviteStatus = when {
        list.inviteExpiresAtEpochMs == null ->
            stringResource(R.string.shared_list_invite_no_expiry)
        list.isInviteExpired() ->
            stringResource(R.string.shared_list_invite_expired)
        else -> stringResource(
            R.string.shared_list_invite_expires,
            formatInviteExpiry(list.inviteExpiresAtEpochMs),
        )
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = list.displayName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = membershipLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = activityProgressLabel(activity),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    activity?.latestTitle?.takeIf { it.isNotBlank() }?.let { latest ->
                        Text(
                            text = stringResource(R.string.shared_list_activity_latest, latest),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    activity?.lastDone?.let { done ->
                        Text(
                            text = stringResource(R.string.shared_completion_last, done.title, completionLabel(done)),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (list.sharingPaused) {
                        Text(
                            text = stringResource(R.string.shared_list_access_paused),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.shared_list_invite_code_label, list.inviteCode),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = inviteStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (list.isInviteExpired()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onArchive) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = stringResource(R.string.shared_list_archive),
                    )
                }
            }
            TextButton(onClick = onShopping, enabled = shareEnabled) {
                Text(stringResource(R.string.shopping_open))
            }
            if (!list.sharingPaused) {
                TextButton(onClick = onCalendar, enabled = shareEnabled && list.sharingId != null) {
                    Text(stringResource(R.string.family_calendar_title))
                }
                if (list.sharingId == null) Text(stringResource(R.string.family_calendar_share_list_first))
                TextButton(onClick = onShare, enabled = shareEnabled) {
                    Text(stringResource(R.string.shared_list_package_share))
                }
            }
            if (list.membership == SharedListMembership.OWNER) {
                if (!list.sharingPaused) {
                    TextButton(onClick = onRenewInvite, enabled = shareEnabled) {
                        Text(stringResource(R.string.shared_list_renew_invite))
                    }
                }
                TextButton(onClick = onManageAccess, enabled = shareEnabled) {
                    Text(stringResource(R.string.shared_list_access_manage))
                }
            }
        }
    }
}

@Composable
private fun SharedListAccessDialog(list: SharedList, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(list.displayName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(if (list.sharingPaused) R.string.shared_list_access_resume_hint
                else R.string.shared_list_access_pause_hint))
                Text(stringResource(R.string.shared_list_access_folder_hint))
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(if (list.sharingPaused) R.string.shared_list_access_resume
                else R.string.shared_list_access_pause))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun activityProgressLabel(activity: SharedListActivity?): String {
    if (activity == null || activity.totalCount == 0) {
        return stringResource(R.string.shared_list_activity_empty)
    }
    return stringResource(
        R.string.shared_list_activity_progress,
        activity.openCount,
        activity.completedCount,
    )
}

private fun formatInviteExpiry(epochMs: Long): String {
    val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
    return Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}

@Composable
private fun CreateSharedListDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, SharedListTemplate) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var template by remember { mutableStateOf(SharedListTemplate.NONE) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_shared_list_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.shared_list_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.shared_list_template_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SharedListTemplate.entries.forEach { option ->
                        FilterChip(
                            selected = template == option,
                            onClick = { template = option },
                            label = {
                                Text(
                                    text = when (option) {
                                        SharedListTemplate.NONE ->
                                            stringResource(R.string.shared_list_template_none)
                                        SharedListTemplate.SHOPPING ->
                                            stringResource(R.string.shared_list_template_shopping)
                                        SharedListTemplate.CHECKLIST ->
                                            stringResource(R.string.shared_list_template_checklist)
                                    },
                                )
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) onConfirm(trimmed, template)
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
private fun JoinSharedListDialog(
    onDismiss: () -> Unit,
    onConfirm: (code: String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.join_shared_list_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(12) },
                    label = { Text(stringResource(R.string.shared_list_join_code_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.join_shared_list_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(code) },
                enabled = code.isNotBlank(),
            ) {
                Text(stringResource(R.string.join_shared_list_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
