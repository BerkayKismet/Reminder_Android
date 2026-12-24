package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.ShoppingItem
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.shoppingKey
import java.text.NumberFormat

@Composable
internal fun ShoppingListDialog(
    list: SharedList,
    linkedTasks: List<Task>,
    state: SharedListPackageUiState,
    viewModel: SharedListPackageViewModel,
    onComplete: (Long, Boolean) -> Unit,
    onCreated: (Long) -> Unit,
    onClose: () -> Unit,
) {
    val tasks = linkedTasks.filter(SharedListPackage::isShareableTask)
    var adding by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var copying by rememberSaveable { mutableStateOf(false) }
    val editing = tasks.firstOrNull { it.id == editingId }
    val resetForm = {
        adding = false
        editingId = null
        copying = false
        viewModel.clearMessage()
    }
    when {
        copying -> CopyShoppingDialog(tasks, state, resetForm) { selected, name ->
            viewModel.copyShoppingList(list.id, selected, name, onCreated)
        }
        adding || editing != null -> ShoppingItemDialog(editing, state, resetForm) { title, details, separate, mergeWith, onResult ->
            viewModel.saveShoppingItem(list.id, title, details, editing, separate, mergeWith) { candidate ->
                if (candidate == null) resetForm()
                onResult(candidate)
            }
        }
        else -> {
            val groups = tasks.sortedWith(compareBy(Task::isCompleted, Task::manualOrder, Task::id))
                .groupBy { shoppingKey(it.shoppingItem?.aisle.orEmpty()) }
                .toSortedMap(compareBy<String> { it.isEmpty() }.thenBy { it })
            AlertDialog(
                onDismissRequest = onClose,
                title = { Text(list.displayName) },
                text = {
                    LazyColumn(Modifier.heightIn(max = 430.dp)) {
                        if (tasks.isEmpty()) item { Text(stringResource(R.string.shopping_empty)) }
                        groups.values.forEach { aisleTasks ->
                            item {
                                Text(
                                    aisleTasks.first().shoppingItem?.aisle?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.shopping_no_aisle),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            items(aisleTasks, key = Task::id) { task ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ShoppingChoice(
                                        task, task.isCompleted, !list.isArchived && !state.busy,
                                        Modifier.weight(1f),
                                    ) { onComplete(task.id, it) }
                                    if (!list.isArchived) {
                                        TextButton(onClick = { editingId = task.id }, enabled = !state.busy) {
                                            Text(stringResource(R.string.shopping_edit))
                                        }
                                    }
                                }
                            }
                        }
                        if (tasks.isNotEmpty()) item {
                            TextButton(onClick = { copying = true }, enabled = !state.busy) {
                                Text(stringResource(R.string.shopping_copy_action))
                            }
                        }
                    }
                },
                confirmButton = {
                    if (!list.isArchived) TextButton(onClick = { adding = true }, enabled = !state.busy) {
                        Text(stringResource(R.string.shopping_add))
                    }
                },
                dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.shopping_close)) } },
            )
        }
    }
}

@Composable
private fun ShoppingItemDialog(
    editing: Task?,
    state: SharedListPackageUiState,
    onDismiss: () -> Unit,
    onSave: (String, ShoppingItem, Boolean, Task?, (Task?) -> Unit) -> Unit,
) {
    var title by rememberSaveable(editing?.id) { mutableStateOf(editing?.title.orEmpty()) }
    var amount by rememberSaveable(editing?.id) { mutableStateOf(editing?.shoppingItem?.amount?.toPlainString() ?: "1") }
    var unit by rememberSaveable(editing?.id) { mutableStateOf(editing?.shoppingItem?.unit.orEmpty()) }
    var aisle by rememberSaveable(editing?.id) { mutableStateOf(editing?.shoppingItem?.aisle.orEmpty()) }
    var candidate by remember { mutableStateOf<Task?>(null) }
    val details = ShoppingItem.parse(amount, unit, aisle)
    fun save(separate: Boolean = false, mergeWith: Task? = null) {
        if (details != null) onSave(title, details, separate, mergeWith) { candidate = it }
    }
    val match = candidate
    AlertDialog(
        onDismissRequest = { if (!state.busy) onDismiss() },
        title = {
            Text(stringResource(when {
                match != null -> R.string.shopping_merge_title
                editing != null -> R.string.shopping_edit
                else -> R.string.shopping_add
            }))
        },
        text = {
            LazyColumn(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (match == null) {
                    item { ShoppingField(title, { title = it }, R.string.shopping_name, !state.busy) }
                    item { ShoppingField(amount, { amount = it }, R.string.shopping_amount, !state.busy, KeyboardType.Decimal) }
                    item { ShoppingField(unit, { unit = it }, R.string.shopping_unit, !state.busy) }
                    item { ShoppingField(aisle, { aisle = it }, R.string.shopping_aisle, !state.busy) }
                } else {
                    item {
                        val combined = match.shoppingItem?.let { existing -> details?.let(existing::combinedWith) }
                        Text(stringResource(R.string.shopping_merge_prompt, match.title, shoppingAmount(combined)))
                        TextButton(onClick = { save(separate = true) }, enabled = !state.busy) {
                            Text(stringResource(R.string.shopping_keep_separate))
                        }
                    }
                }
                state.message?.let { message -> item { Text(stringResource(message), color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { save(mergeWith = match) },
                enabled = !state.busy && details != null && title.trim().length in 1..4096,
            ) { Text(stringResource(if (match == null) R.string.shopping_save else R.string.shopping_merge)) }
        },
        dismissButton = {
            TextButton(onClick = { if (match == null) onDismiss() else candidate = null }, enabled = !state.busy) {
                Text(stringResource(R.string.shopping_back))
            }
        },
    )
}

@Composable
private fun CopyShoppingDialog(
    tasks: List<Task>,
    state: SharedListPackageUiState,
    onDismiss: () -> Unit,
    onCopy: (Set<Long>, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf(longArrayOf()) }
    val selection = selected.toSet().intersect(tasks.mapTo(mutableSetOf(), Task::id))
    AlertDialog(
        onDismissRequest = { if (!state.busy) onDismiss() },
        title = { Text(stringResource(R.string.shopping_copy_action)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                item { ShoppingField(name, { name = it }, R.string.shopping_new_list_name, !state.busy) }
                items(tasks, key = Task::id) { task ->
                    ShoppingChoice(task, task.id in selection, !state.busy) { checked ->
                        selected = (if (checked) selection + task.id else selection - task.id).toLongArray()
                    }
                }
                state.message?.let { message -> item { Text(stringResource(message), color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCopy(selection, name) },
                enabled = !state.busy && selection.isNotEmpty() && name.trim().length in 1..4096,
            ) { Text(stringResource(R.string.shopping_copy_create)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.busy) { Text(stringResource(R.string.shopping_back)) }
        },
    )
}

@Composable
private fun ShoppingChoice(
    task: Task,
    checked: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Column {
            Text(task.title)
            task.shoppingItem?.let { Text(shoppingAmount(it), style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun ShoppingField(
    value: String,
    onChange: (String) -> Unit,
    label: Int,
    enabled: Boolean,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
    )
}

internal fun shoppingAmount(item: ShoppingItem?): String {
    if (item == null) return ""
    val amount = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 3 }
    return "${amount.format(item.amount)} ${item.unit}"
}
