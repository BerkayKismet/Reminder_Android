package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.storage.StorageCleanupPreview
import com.example.lifeos.domain.storage.StorageFileStatus
import com.example.lifeos.domain.storage.StorageInventoryEntry
import com.example.lifeos.domain.storage.StorageLinkKind
import com.example.lifeos.ui.components.AppSurface
import com.example.lifeos.ui.components.CatalogListScaffold
import com.example.lifeos.ui.components.EmptyState
import com.example.lifeos.ui.storage.StorageUiState
import com.example.lifeos.ui.storage.StorageUserAction

@Composable
fun StorageScreen(
    state: StorageUiState,
    onAction: (StorageUserAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    state.cleanupPreview?.let { preview ->
        CleanupPreviewDialog(
            preview = preview,
            busy = state.cleanupBusy,
            onConfirm = { onAction(StorageUserAction.ConfirmCleanup) },
            onDismiss = { onAction(StorageUserAction.CancelCleanupPreview) },
        )
    }

    CatalogListScaffold(
        title = stringResource(R.string.storage_title),
        onBack = onBack,
        isEmpty = !state.loading && state.inventory.entries.isEmpty(),
        emptyContent = {
            EmptyState(
                title = stringResource(R.string.storage_empty),
                subtitle = stringResource(R.string.storage_empty_hint),
                icon = Icons.Outlined.FolderOpen,
            )
        },
        modifier = modifier,
        topBarActions = {
            IconButton(
                onClick = { onAction(StorageUserAction.Refresh) },
                enabled = !state.loading && !state.cleanupBusy,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.storage_refresh_cd),
                )
            }
        },
    ) {
        if (state.loading) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            return@CatalogListScaffold
        }

        item {
            val inventory = state.inventory
            Text(
                text = stringResource(
                    R.string.storage_summary,
                    formatStorageSize(inventory.totalBytes, resources),
                    inventory.inUseEntries.size,
                    inventory.orphanEntries.size,
                ),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            Text(
                text = stringResource(R.string.storage_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            if (inventory.orphanEntries.isNotEmpty()) {
                Button(
                    onClick = { onAction(StorageUserAction.RequestCleanupPreview) },
                    enabled = !state.cleanupBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(stringResource(R.string.storage_cleanup))
                }
            }
        }

        items(
            items = state.inventory.entries,
            key = { it.relativePath },
        ) { entry ->
            StorageRow(
                entry = entry,
                sizeLabel = formatStorageSize(entry.sizeBytes, resources),
            )
        }
    }
}

@Composable
private fun StorageRow(
    entry: StorageInventoryEntry,
    sizeLabel: String,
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
                    text = entry.displayName,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = storageLinkLabel(entry),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = sizeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (entry.status == StorageFileStatus.ORPHAN) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun storageLinkLabel(entry: StorageInventoryEntry): String {
    if (entry.status == StorageFileStatus.ORPHAN) {
        return stringResource(R.string.storage_orphan_label)
    }
    val title = entry.linkTitle
    return when {
        title == null -> stringResource(R.string.storage_link_missing)
        entry.linkKind == StorageLinkKind.TASK ->
            stringResource(R.string.storage_link_task, title)
        entry.linkKind == StorageLinkKind.PERSON ->
            stringResource(R.string.storage_link_person, title)
        entry.linkKind == StorageLinkKind.ASSET ->
            stringResource(R.string.storage_link_asset, title)
        entry.linkKind == StorageLinkKind.PROJECT ->
            stringResource(R.string.storage_link_project, title)
        else -> stringResource(R.string.storage_link_missing)
    }
}

@Composable
private fun CleanupPreviewDialog(
    preview: StorageCleanupPreview,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val resources = LocalResources.current
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.DeleteSweep,
                contentDescription = null,
            )
        },
        title = { Text(stringResource(R.string.storage_cleanup_preview_title)) },
        text = {
            if (preview.isEmpty) {
                Text(stringResource(R.string.storage_cleanup_preview_empty))
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.storage_cleanup_preview_summary,
                            preview.candidates.size,
                            formatStorageSize(preview.reclaimableBytes, resources),
                        ),
                    )
                    preview.candidates.forEach { entry ->
                        Text(
                            text = "${entry.displayName} · ${formatStorageSize(entry.sizeBytes, resources)}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!preview.isEmpty) {
                TextButton(
                    onClick = onConfirm,
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.storage_cleanup_confirm))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy,
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun formatStorageSize(bytes: Long, resources: android.content.res.Resources): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024L -> resources.getString(R.string.storage_size_bytes, safe.toInt())
        safe < (1024L * 1024L) -> resources.getString(
            R.string.storage_size_kb,
            safe / 1024.0,
        )
        else -> resources.getString(
            R.string.storage_size_mb,
            safe / (1024.0 * 1024.0),
        )
    }
}
