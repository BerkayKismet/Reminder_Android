package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.TodayFocusFilter
import com.example.lifeos.domain.TodayFocusRules
import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.Task

@Composable
internal fun TodayFocusFilters(
    filter: TodayFocusFilter,
    onMinutesChange: (Int?) -> Unit,
    onEnergyChange: (String?) -> Unit,
) {
    val durations = listOf(null, 5, 10, 15, 30, 60)
    TodayFocusFilterMenu(filter.maxMinutes, durations, onMinutesChange) { minutes ->
        if (minutes == null) stringResource(R.string.today_focus_duration_any)
        else stringResource(R.string.today_focus_duration_limit, minutes)
    }
    TodayFocusFilterMenu(filter.maxEnergy, listOf(null) + ContextTags.energyEntries, onEnergyChange) { energy ->
        if (energy == null) stringResource(R.string.today_focus_energy_any)
        else stringResource(R.string.today_focus_energy_limit, todayFocusEnergyLabel(energy))
    }
}

@Composable
private fun <T> TodayFocusFilterMenu(
    selected: T,
    options: List<T>,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) { Text(label(selected)) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun TodayFocusSelectionDialog(
    tasks: List<Task>,
    suggestedSelection: List<Long>,
    onDismiss: () -> Unit,
    onSave: (List<Long>) -> Unit,
) {
    var selection by rememberSaveable { mutableStateOf(suggestedSelection.toLongArray()) }
    val availableIds = tasks.mapTo(hashSetOf(), Task::id)
    val selected = selection.filter(availableIds::contains)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.today_focus_manage)) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                item { Text(stringResource(R.string.today_focus_choose_hint)) }
                items(tasks, key = Task::id) { task ->
                    val checked = task.id in selected
                    val enabled = checked || selected.size < TodayFocusRules.DEFAULT_LIMIT
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(checked, enabled = enabled, role = Role.Checkbox) { select ->
                                selection = if (select) (selected + task.id).toLongArray()
                                else (selected - task.id).toLongArray()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
                        Text(task.title, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected) }) {
                Text(stringResource(R.string.today_focus_pin))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
internal fun todayFocusReason(task: Task, filter: TodayFocusFilter, pinned: Boolean): String? {
    if (pinned) return stringResource(R.string.today_focus_pinned)
    if (!filter.isActive) return null
    val minutes = task.estimatedMinutes?.takeIf { filter.maxMinutes != null }?.let {
        stringResource(R.string.today_focus_reason_minutes, it)
    }
    val energy = ContextTags.normalize(task.contextTag)?.takeIf { filter.maxEnergy != null }?.let {
        stringResource(R.string.today_focus_reason_energy, todayFocusEnergyLabel(it))
    }
    return listOfNotNull(minutes, energy).joinToString(" · ")
}

@Composable
private fun todayFocusEnergyLabel(energy: String): String = stringResource(
    when (energy) {
        ContextTags.ENERGY_LOW -> R.string.energy_low
        ContextTags.ENERGY_MEDIUM -> R.string.energy_medium
        else -> R.string.energy_high
    },
)
