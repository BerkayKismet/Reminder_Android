package com.example.lifeos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lifeos.R
import com.example.lifeos.domain.LifeLinkRules
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenPrerequisite

@Composable
internal fun AddTaskLinkSection(
    state: AddTaskEditorState,
    people: List<Person>,
    assets: List<Asset>,
    sharedLists: List<SharedList>,
) {
    if (LifeLinkRules.canLinkToPerson(state.itemKind)) {
        LinkedEntityPicker(
            title = stringResource(R.string.person_picker_label),
            items = people,
            selectedId = state.selectedPersonId,
            itemId = Person::id,
            itemText = Person::displayName,
            onSelect = { state.selectedPersonId = it },
        )
    }
    if (LifeLinkRules.canLinkToAsset(state.itemKind)) {
        LinkedEntityPicker(
            title = stringResource(R.string.asset_picker_label),
            items = assets,
            selectedId = state.selectedAssetId,
            itemId = Asset::id,
            itemText = Asset::displayName,
            onSelect = { state.selectedAssetId = it },
        )
    }
    if (LifeLinkRules.canLinkToSharedList(state.itemKind) && sharedLists.isNotEmpty()) {
        LinkedEntityPicker(
            title = stringResource(R.string.shared_list_picker_label),
            items = sharedLists,
            selectedId = state.selectedSharedListId,
            itemId = SharedList::id,
            itemText = SharedList::displayName,
            onSelect = { state.selectedSharedListId = it },
        )
    }
}

@Composable
internal fun AddTaskCategorySection(
    categories: List<Category>,
    selectedCategoryId: Long?,
    onSelect: (Long?) -> Unit,
    onManageCategories: () -> Unit,
) {
    Text(
        text = stringResource(R.string.category_label),
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    if (categories.isEmpty()) {
        Text(
            text = stringResource(R.string.no_categories),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onManageCategories) {
            Text(stringResource(R.string.manage_categories))
        }
    } else {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 16.dp),
        ) {
            items(categories) { category ->
                UserCategoryChip(
                    category = category,
                    isSelected = selectedCategoryId == category.id,
                ) {
                    onSelect(if (selectedCategoryId == category.id) null else category.id)
                }
            }
        }
    }
}

@Composable
private fun UserCategoryChip(
    category: Category,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    Color.Transparent
                },
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = category.name,
            fontSize = 12.sp,
            color = contentColor,
        )
    }
}

@Composable
internal fun <T> LinkedEntityPicker(
    title: String,
    items: List<T>,
    selectedId: Long?,
    itemId: (T) -> Long,
    itemText: (T) -> String,
    onSelect: (Long?) -> Unit,
) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 16.dp),
    ) {
        item {
            FilterChip(
                selected = selectedId == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.link_none_option)) },
            )
        }
        items(items, key = itemId) { item ->
            val id = itemId(item)
            FilterChip(
                selected = selectedId == id,
                onClick = { onSelect(if (selectedId == id) null else id) },
                label = { Text(itemText(item)) },
            )
        }
    }
}

@Composable
internal fun AddTaskPlanningSection(
    state: AddTaskEditorState,
    projects: List<Project>,
    linkableTasks: List<Task>,
    editingTaskId: Long?,
) {
    Text(
        text = stringResource(R.string.gtd_picker_label),
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        items(GtdStatus.entries) { status ->
            FilterChip(
                selected = state.gtdStatus == status,
                onClick = { state.gtdStatus = status },
                label = { Text(gtdLabel(status)) },
            )
        }
    }
    Text(
        text = stringResource(R.string.gtd_scheduled_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 16.dp),
    )
    if (projects.isNotEmpty()) {
        LinkedEntityPicker(
            title = stringResource(R.string.project_picker_label),
            items = projects,
            selectedId = state.selectedProjectId,
            itemId = Project::id,
            itemText = Project::title,
            onSelect = { state.selectedProjectId = it },
        )
    }
    val selectedIds = (listOfNotNull(state.blockedByTaskId) + state.additionalPrerequisiteIds).distinct()
    val candidates = linkableTasks.filter { it.id != editingTaskId && it.kind == LifeItemKind.TASK }
    if (candidates.isEmpty() && selectedIds.isEmpty()) return

    val tasksById = linkableTasks.associateBy(Task::id)
    val remaining = selectedIds.count { tasksById[it]?.isOpenPrerequisite == true }
    Text(
        text = stringResource(R.string.blocked_by_picker_label),
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text = stringResource(R.string.prerequisite_progress, remaining, selectedIds.size),
        style = MaterialTheme.typography.bodySmall,
    )
    if (selectedIds.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(selectedIds, key = { it }) { id ->
                val prerequisite = tasksById[id]
                val status = when {
                    prerequisite == null -> stringResource(R.string.prerequisite_unavailable)
                    prerequisite.isOpenPrerequisite -> stringResource(R.string.prerequisite_pending)
                    else -> stringResource(R.string.prerequisite_completed)
                }
                FilterChip(
                    selected = true,
                    onClick = {
                        val updated = selectedIds - id
                        state.blockedByTaskId = updated.firstOrNull()
                        state.additionalPrerequisiteIds = updated.drop(1)
                    },
                    label = { Text(stringResource(R.string.prerequisite_selected, prerequisite?.title ?: "#$id", status)) },
                )
            }
        }
    }
    val available = candidates.filter { it.id !in selectedIds }
    if (available.isNotEmpty()) {
        Text(
            text = stringResource(R.string.prerequisite_add),
            style = MaterialTheme.typography.bodySmall,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 16.dp),
        ) {
            items(available, key = Task::id) { prerequisite ->
                FilterChip(
                    selected = false,
                    onClick = {
                        val updated = selectedIds + prerequisite.id
                        state.blockedByTaskId = updated.first()
                        state.additionalPrerequisiteIds = updated.drop(1)
                    },
                    label = { Text(prerequisite.title) },
                )
            }
        }
    }
}

@Composable
private fun gtdLabel(status: GtdStatus): String {
    return stringResource(
        when (status) {
            GtdStatus.INBOX -> R.string.gtd_inbox
            GtdStatus.NEXT -> R.string.gtd_next
            GtdStatus.WAITING -> R.string.gtd_waiting
            GtdStatus.SOMEDAY -> R.string.gtd_someday
        },
    )
}

@Composable
internal fun AddTaskStarRow(
    isStarred: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp)
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                imageVector = if (isStarred) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = stringResource(R.string.star_task_cd),
                tint = if (isStarred) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Text(
            text = stringResource(if (isStarred) R.string.unstar_task else R.string.star_task),
            modifier = Modifier.weight(1f),
            fontSize = 16.sp,
        )
    }
}

@Composable
internal fun AddTaskPrivateRow(
    isPrivate: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp)
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                imageVector = if (isPrivate) Icons.Filled.Lock else Icons.Filled.LockOpen,
                contentDescription = stringResource(R.string.private_task_cd),
                tint = if (isPrivate) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    if (isPrivate) R.string.private_task else R.string.private_task_off,
                ),
                fontSize = 16.sp,
            )
            Text(
                text = stringResource(R.string.private_task_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
