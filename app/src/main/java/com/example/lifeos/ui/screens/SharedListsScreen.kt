package com.example.lifeos.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.FamilyBoard
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListActivity
import com.example.lifeos.domain.model.SharedListMembership
import com.example.lifeos.domain.model.SharedListTemplate
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.components.BackupStatusLabels
import com.example.lifeos.ui.components.EmptyState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun SharedListsScreen(
    sharedLists: List<SharedList>,
    linkedTasksBySharedListId: Map<Long, List<Task>>,
    familyBoard: FamilyBoard,
    onBack: () -> Unit,
    onCreateList: (String, SharedListTemplate) -> Unit,
    onJoinByCode: (String, String) -> Unit,
    onArchiveList: (Long) -> Unit,
    onRenewInvite: (Long) -> Unit,
    onOpenTask: (Task) -> Unit,
    modifier: Modifier = Modifier,
    syncOptInEnabled: Boolean = false,
    lastG1SyncAtEpochMillis: Long? = null,
) {
    var showCreate by remember { mutableStateOf(value = false) }
    var showJoin by remember { mutableStateOf(value = false) }
    var detailListId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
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
                    familyBoard = familyBoard,
                    syncOptInEnabled = syncOptInEnabled,
                    lastG1SyncAtEpochMillis = lastG1SyncAtEpochMillis,
                    onOpenTask = onOpenTask,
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
                        familyBoard = familyBoard,
                        syncOptInEnabled = syncOptInEnabled,
                        lastG1SyncAtEpochMillis = lastG1SyncAtEpochMillis,
                        onOpenTask = onOpenTask,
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
                        onArchive = { onArchiveList(list.id) },
                    ) { onRenewInvite(list.id) }
                }
            }
        }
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
        ) { code, name ->
            onJoinByCode(code, name)
            showJoin = false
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
    syncOptInEnabled: Boolean,
    lastG1SyncAtEpochMillis: Long?,
    onOpenTask: (Task) -> Unit,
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
        if (familyBoard.openItems.isEmpty() && familyBoard.recentCompleted.isEmpty()) {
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
                Text(
                    text = stringResource(
                        R.string.family_board_item,
                        item.task.title,
                        item.sharedList.displayName,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTask(item.task) }
                        .padding(vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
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
                Text(
                    text = stringResource(
                        R.string.family_board_item,
                        item.task.title,
                        item.sharedList.displayName,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTask(item.task) }
                        .padding(vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SharedListRow(
    list: SharedList,
    activity: SharedListActivity?,
    onOpen: () -> Unit,
    onArchive: () -> Unit,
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
                    Text(
                        text = stringResource(
                            R.string.shared_list_invite_code_label,
                            list.inviteCode,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = inviteStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (list.isInviteExpired()) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = onArchive) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = stringResource(R.string.shared_list_archive),
                    )
                }
            }
            if (list.membership == SharedListMembership.OWNER) {
                TextButton(onClick = onRenewInvite) {
                    Text(stringResource(R.string.shared_list_renew_invite))
                }
            }
        }
    }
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
    onConfirm: (code: String, name: String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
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
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.shared_list_name_label)) },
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
                onClick = { onConfirm(code, name) },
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
