package com.example.lifeos.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Project
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun SelectionActionBar(
    selectedCount: Int,
    showArchivedOnly: Boolean,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onCompleteSelected: () -> Unit,
    onArchiveSelected: () -> Unit,
    onUnarchiveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    categories: List<Category> = emptyList(),
    projects: List<Project> = emptyList(),
    onMoveSelectedToToday: () -> Unit = {},
    onMoveSelectedToTomorrow: () -> Unit = {},
    onMoveSelectedToThisEvening: () -> Unit = {},
    onMoveSelectedToDate: (LocalDate) -> Unit = {},
    onMoveSelectedToCategory: (Long) -> Unit = {},
    onMoveSelectedToProject: (Long?) -> Unit = {},
) {
    var showDeleteConfirm by remember { mutableStateOf(value = false) }
    var showDatePicker by remember { mutableStateOf(value = false) }
    var showCategoryPicker by remember { mutableStateOf(value = false) }
    var showProjectPicker by remember { mutableStateOf(value = false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExit) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cancel),
                        )
                    }
                    Text(
                        text = pluralStringResource(
                            R.plurals.selection_count,
                            selectedCount,
                            selectedCount,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row {
                    IconButton(onClick = onSelectAll) {
                        Icon(
                            imageVector = Icons.Default.SelectAll,
                            contentDescription = stringResource(R.string.selection_select_all),
                        )
                    }
                    if (!showArchivedOnly) {
                        IconButton(
                            onClick = onCompleteSelected,
                            enabled = selectedCount > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = stringResource(R.string.selection_complete),
                            )
                        }
                        TextButton(
                            onClick = onMoveSelectedToToday,
                            enabled = selectedCount > 0,
                        ) {
                            Text(stringResource(R.string.selection_move_today))
                        }
                        TextButton(
                            onClick = onMoveSelectedToTomorrow,
                            enabled = selectedCount > 0,
                        ) {
                            Text(stringResource(R.string.selection_move_tomorrow))
                        }
                        TextButton(
                            onClick = onMoveSelectedToThisEvening,
                            enabled = selectedCount > 0,
                        ) {
                            Text(stringResource(R.string.selection_move_evening))
                        }
                        TextButton(
                            onClick = { showDatePicker = true },
                            enabled = selectedCount > 0,
                        ) {
                            Text(stringResource(R.string.selection_move_date))
                        }
                        if (categories.isNotEmpty()) {
                            TextButton(
                                onClick = { showCategoryPicker = true },
                                enabled = selectedCount > 0,
                            ) {
                                Text(stringResource(R.string.selection_move_category))
                            }
                        }
                        TextButton(
                            onClick = { showProjectPicker = true },
                            enabled = selectedCount > 0,
                        ) {
                            Text(stringResource(R.string.selection_move_project))
                        }
                        IconButton(
                            onClick = onArchiveSelected,
                            enabled = selectedCount > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Archive,
                                contentDescription = stringResource(R.string.selection_archive),
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onUnarchiveSelected,
                            enabled = selectedCount > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Unarchive,
                                contentDescription = stringResource(R.string.selection_unarchive),
                            )
                        }
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = selectedCount > 0,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.selection_delete),
                        )
                    }
                }
            }
            if (selectedCount > 0) {
                TextButton(onClick = onClearSelection) {
                    Text(stringResource(R.string.selection_clear))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_selected_title)) },
            text = {
                Text(
                    pluralStringResource(
                        R.plurals.delete_selected_message,
                        selectedCount,
                        selectedCount,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSelected()
                    },
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.now()
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            showDatePicker = false
                            onMoveSelectedToDate(date)
                        }
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showCategoryPicker) {
        BulkPickDialog(
            title = stringResource(R.string.selection_move_category_title),
            onDismiss = { showCategoryPicker = false },
        ) {
            categories.forEach { category ->
                Text(
                    text = category.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showCategoryPicker = false
                            onMoveSelectedToCategory(category.id)
                        }
                        .padding(vertical = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }

    if (showProjectPicker) {
        BulkPickDialog(
            title = stringResource(R.string.selection_move_project_title),
            onDismiss = { showProjectPicker = false },
        ) {
            Text(
                text = stringResource(R.string.selection_clear_project),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showProjectPicker = false
                        onMoveSelectedToProject(null)
                    }
                    .padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            projects.forEach { project ->
                Text(
                    text = project.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showProjectPicker = false
                            onMoveSelectedToProject(project.id)
                        }
                        .padding(vertical = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun BulkPickDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                content()
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
