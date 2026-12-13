package com.example.lifeos.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.Task
import com.example.lifeos.ui.components.CatalogListScaffold
import com.example.lifeos.ui.components.EmptyState

@Composable
fun ProjectsScreen(
    projects: List<Project>,
    categories: List<Category>,
    linkedTasksByProjectId: Map<Long, List<Task>>,
    onBack: () -> Unit,
    onUpsertProject: (Project) -> Unit,
    onArchiveProject: (Long) -> Unit,
    onOpenTask: (Task) -> Unit,
    modifier: Modifier = Modifier,
    initialRecordId: Long? = null,
) {
    var editing by remember { mutableStateOf<Project?>(null) }
    var isAdding by remember { mutableStateOf(value = false) }
    var detailProjectId by rememberSaveable { mutableStateOf(initialRecordId) }

    CatalogListScaffold(
        title = stringResource(R.string.projects_title),
        onBack = onBack,
        isEmpty = projects.isEmpty(),
        emptyContent = {
            EmptyState(
                title = stringResource(R.string.projects_empty),
                subtitle = stringResource(R.string.projects_empty_hint),
                icon = Icons.Outlined.AccountTree,
            )
        },
        modifier = modifier,
        onAdd = { isAdding = true },
        addContentDescription = stringResource(R.string.add_project_cd),
    ) {
        items(projects, key = Project::id) { project ->
            ProjectRow(
                project = project,
                categoryName = categories.find { it.id == project.categoryId }?.name,
                onOpen = { detailProjectId = project.id },
                onEdit = { editing = project },
            ) { onArchiveProject(project.id) }
        }
    }

    if (isAdding || (editing != null)) {
        ProjectEditorDialog(
            initial = editing,
            categories = categories,
            onDismiss = {
                isAdding = false
                editing = null
            },
        ) { project ->
            onUpsertProject(project)
            isAdding = false
            editing = null
        }
    }

    detailProjectId?.let { id ->
        val project = projects.find { it.id == id }
        if (project != null) {
            LinkedItemsDialog(
                title = project.title,
                emptyLabel = stringResource(R.string.project_linked_tasks_empty),
                tasks = linkedTasksByProjectId[id].orEmpty(),
                onDismiss = {
                    if (initialRecordId != null) onBack() else detailProjectId = null
                },
                onOpenTask = {
                    detailProjectId = null
                    onOpenTask(it)
                },
                sectionLabelRes = R.string.project_linked_tasks,
            )
        }
    }
}

@Composable
private fun ProjectRow(
    project: Project,
    categoryName: String?,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = buildString {
                        append(projectStatusLabel(project.status))
                        if (!categoryName.isNullOrBlank()) {
                            append(" · ")
                            append(categoryName)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.edit_project_cd),
                )
            }
            IconButton(onClick = onArchive) {
                Icon(
                    imageVector = Icons.Default.Archive,
                    contentDescription = stringResource(R.string.project_archive),
                )
            }
        }
    }
}

@Composable
private fun ProjectEditorDialog(
    initial: Project?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onConfirm: (Project) -> Unit,
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var status by remember(initial?.id) {
        mutableStateOf(initial?.status ?: ProjectStatus.ACTIVE)
    }
    var categoryId by remember(initial?.id) {
        mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.add_project_title else R.string.edit_project_title,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.project_title_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.project_notes_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.project_status_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ProjectStatus.entries) { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(projectStatusLabel(option)) },
                        )
                    }
                }
                if (categories.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.project_area_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = Category::id) { category ->
                            FilterChip(
                                selected = categoryId == category.id,
                                onClick = { categoryId = category.id },
                                label = { Text(category.name) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedCategory = categoryId ?: return@Button
                    if (title.isBlank()) return@Button
                    onConfirm(
                        Project(
                            id = initial?.id ?: 0L,
                            title = title.trim(),
                            categoryId = resolvedCategory,
                            status = status,
                            targetDate = initial?.targetDate,
                            notes = notes.trim().takeIf { it.isNotEmpty() },
                            createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                            isArchived = initial?.isArchived == true,
                        ),
                    )
                },
                enabled = title.isNotBlank() && (categoryId != null),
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
private fun projectStatusLabel(status: ProjectStatus): String = stringResource(
    when (status) {
        ProjectStatus.ACTIVE -> R.string.project_status_active
        ProjectStatus.ON_HOLD -> R.string.project_status_on_hold
        ProjectStatus.DONE -> R.string.project_status_done
    },
)
