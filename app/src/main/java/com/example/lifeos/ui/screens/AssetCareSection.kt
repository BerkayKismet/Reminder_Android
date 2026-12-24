package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.CareTemplate
import com.example.lifeos.domain.CareTemplates
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task

/** Seçilen işler, hedef liste (null ise [newListName] ile yeni liste) ve sonuç bildirimi. */
typealias CreateCareTasks = (
    templates: List<CareTemplate>,
    sharedListId: Long?,
    newListName: String,
    onResult: (Boolean) -> Unit,
) -> Unit

@Composable
internal fun AssetCareSection(
    asset: Asset,
    tasks: List<Task>,
    sharedLists: List<SharedList>,
    onCreate: CreateCareTasks,
) {
    val templates = CareTemplates.forType(asset.assetType)
    if (templates.isEmpty()) return
    var adding by rememberSaveable(asset.id) { mutableStateOf(false) }

    TextButton(onClick = { adding = true }) {
        Text(stringResource(R.string.care_add))
    }
    if (adding) {
        val openTitles = tasks.filter { !it.isCompleted && !it.isArchived && !it.isInTrash }
            .map(Task::title).toSet()
        CareDialog(
            asset = asset,
            templates = templates,
            openTitles = openTitles,
            sharedLists = sharedLists.filterNot { it.isArchived },
            onDismiss = { adding = false },
            onCreate = onCreate,
        )
    }
}

/** Yazma başarısız olursa seçimlerle açık kalır. */
@Composable
private fun CareDialog(
    asset: Asset,
    templates: List<CareTemplate>,
    openTitles: Set<String>,
    sharedLists: List<SharedList>,
    onDismiss: () -> Unit,
    onCreate: CreateCareTasks,
) {
    var selected by rememberSaveable { mutableStateOf(listOf<String>()) }
    var intervals by rememberSaveable {
        mutableStateOf(templates.map { it.everyDays.toString() })
    }
    val defaultListName = stringResource(R.string.care_list_default, asset.displayName)
    var newListName by rememberSaveable { mutableStateOf(defaultListName) }
    // Daha önce bu varlık için açılan liste varsa o seçili gelir.
    var listId by rememberSaveable {
        mutableStateOf(sharedLists.firstOrNull { it.displayName == defaultListName }?.id)
    }
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }

    val chosen = templates.mapIndexedNotNull { index, template ->
        if (template.title !in selected) return@mapIndexedNotNull null
        template.copy(everyDays = intervals[index].toIntOrNull() ?: 0)
    }
    val listReady = sharedLists.any { it.id == listId } || newListName.isNotBlank()

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.care_add)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.care_hint), style = MaterialTheme.typography.bodySmall)
                templates.forEachIndexed { index, template ->
                    val exists = CareTemplates.taskTitle(asset.displayName, template) in openTitles
                    val checked = template.title in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(checked, enabled = !exists && !saving, role = Role.Checkbox) {
                                selected = if (it) selected + template.title else selected - template.title
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Checkbox(checked = checked || exists, onCheckedChange = null, enabled = !exists)
                        Text(
                            if (exists) stringResource(R.string.care_already_open, template.title)
                            else template.title,
                        )
                    }
                    if (checked && !exists) {
                        OutlinedTextField(
                            value = intervals[index],
                            onValueChange = { value ->
                                intervals = intervals.toMutableList().also {
                                    it[index] = value.filter(Char::isDigit).take(4)
                                }
                            },
                            label = { Text(stringResource(R.string.care_every_days, template.title)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Text(stringResource(R.string.care_list_label), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sharedLists.forEach { list ->
                        FilterChip(
                            selected = listId == list.id,
                            onClick = { listId = list.id },
                            label = { Text(list.displayName) },
                        )
                    }
                    FilterChip(
                        selected = sharedLists.none { it.id == listId },
                        onClick = { listId = null },
                        label = { Text(stringResource(R.string.care_list_new)) },
                    )
                }
                if (sharedLists.none { it.id == listId }) {
                    OutlinedTextField(
                        value = newListName,
                        onValueChange = { newListName = it },
                        label = { Text(stringResource(R.string.shared_list_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (failed) {
                    Text(stringResource(R.string.care_failed), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving && listReady && chosen.isNotEmpty() && chosen.all { it.everyDays > 0 },
                onClick = {
                    saving = true
                    failed = false
                    onCreate(chosen, listId?.takeIf { id -> sharedLists.any { it.id == id } }, newListName) { saved ->
                        saving = false
                        if (saved) onDismiss() else failed = true
                    }
                },
            ) {
                Text(stringResource(R.string.care_create))
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
