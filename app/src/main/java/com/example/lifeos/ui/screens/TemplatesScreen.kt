package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.ui.components.AppSurface
import com.example.lifeos.ui.components.CatalogListScaffold
import com.example.lifeos.ui.components.EmptyState

@Composable
fun TemplatesScreen(
    templates: List<TaskTemplate>,
    onBack: () -> Unit,
    onEdit: (templateId: String, name: String, title: String, description: String) -> Unit,
    onDuplicate: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = templates.find { it.id == editingId }

    CatalogListScaffold(
        title = stringResource(R.string.templates_title),
        onBack = onBack,
        isEmpty = templates.isEmpty(),
        emptyContent = {
            EmptyState(
                title = stringResource(R.string.templates_empty),
                subtitle = stringResource(R.string.templates_empty_hint),
                icon = Icons.Outlined.Description,
            )
        },
        modifier = modifier,
    ) {
        item {
            Text(
                text = stringResource(R.string.templates_delete_keeps_tasks),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
        itemsIndexed(templates, key = { _, template -> template.id }) { index, template ->
            TemplateRow(
                template = template,
                canMoveUp = index > 0,
                canMoveDown = index < templates.lastIndex,
                onEdit = { editingId = template.id },
                onDuplicate = { onDuplicate(template.id) },
                onMoveUp = { onMoveUp(template.id) },
                onMoveDown = { onMoveDown(template.id) },
                onDelete = { onDelete(template.id) },
            )
        }
    }

    if (editing != null) {
        TemplateEditDialog(
            template = editing,
            onDismiss = { editingId = null },
            onConfirm = { name, title, description ->
                onEdit(editing.id, name, title, description)
                editingId = null
            },
        )
    }
}

@Composable
private fun TemplateRow(
    template: TaskTemplate,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    AppSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentPadding = 12.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = template.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (template.builtIn) {
                        Text(
                            text = stringResource(R.string.template_builtin_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.template_edit),
                    )
                }
                IconButton(onClick = onDuplicate) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.template_duplicate_cd),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.template_delete_cd),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.template_move_up_cd),
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.template_move_down_cd),
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateEditDialog(
    template: TaskTemplate,
    onDismiss: () -> Unit,
    onConfirm: (name: String, title: String, description: String) -> Unit,
) {
    var name by rememberSaveable(template.id) { mutableStateOf(template.name) }
    var title by rememberSaveable(template.id) { mutableStateOf(template.title) }
    var description by rememberSaveable(template.id) {
        mutableStateOf(template.description)
    }
    val canSave = name.isNotBlank() && title.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.template_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.template_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.template_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.template_description_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, title, description) },
                enabled = canSave,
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
