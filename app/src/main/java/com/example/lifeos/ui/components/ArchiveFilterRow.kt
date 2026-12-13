package com.example.lifeos.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.lifeos.R

@Composable
fun ArchiveFilterRow(
    showArchivedOnly: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToggleFilterRow(
        label = stringResource(R.string.archive_task),
        chipLabel = stringResource(R.string.archive_only),
        selected = showArchivedOnly,
        selectedIcon = Icons.Filled.Archive,
        unselectedIcon = Icons.Outlined.Archive,
        onToggle = onToggle,
        modifier = modifier,
    )
}
