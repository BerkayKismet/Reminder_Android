package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TrashRules
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.components.AppSurface
import com.example.lifeos.ui.components.CatalogListScaffold
import com.example.lifeos.ui.components.EmptyState

@Composable
fun TrashScreen(
    tasks: List<Task>,
    onBack: () -> Unit,
    onRestore: (Task) -> Unit,
    onPurge: (Task) -> Unit,
    modifier: Modifier = Modifier,
    nowEpochMillis: Long = System.currentTimeMillis(),
) {
    CatalogListScaffold(
        title = stringResource(R.string.trash_title),
        onBack = onBack,
        isEmpty = tasks.isEmpty(),
        emptyContent = {
            EmptyState(
                title = stringResource(R.string.trash_empty),
                subtitle = stringResource(R.string.trash_empty_hint),
                icon = Icons.Outlined.RestoreFromTrash,
            )
        },
        modifier = modifier,
    ) {
        item {
            Text(
                text = stringResource(R.string.trash_retention_hint, TrashRules.RETENTION_DAYS),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
        items(tasks, key = Task::id) { task ->
            TrashRow(
                task = task,
                daysRemaining = TrashRules.daysRemaining(
                    deletedAtEpochMillis = task.deletedAt ?: nowEpochMillis,
                    nowEpochMillis = nowEpochMillis,
                ),
                onRestore = { onRestore(task) },
                onPurge = { onPurge(task) },
            )
        }
    }
}

@Composable
private fun TrashRow(
    task: Task,
    daysRemaining: Int,
    onRestore: () -> Unit,
    onPurge: () -> Unit,
) {
    AppSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentPadding = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.trash_days_remaining,
                        daysRemaining,
                        daysRemaining,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (task.subtasks.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.trash_subtasks_count,
                            task.subtasks.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onRestore) {
                Icon(
                    imageVector = Icons.Outlined.RestoreFromTrash,
                    contentDescription = stringResource(R.string.trash_restore_cd),
                )
            }
            IconButton(onClick = onPurge) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = stringResource(R.string.trash_purge_cd),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
