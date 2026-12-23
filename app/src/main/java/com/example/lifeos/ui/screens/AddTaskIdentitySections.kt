package com.example.lifeos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lifeos.R
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.model.ContextTags
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.HabitUnit
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.model.UserPreferences

@Composable
internal fun AddTaskTemplateRow(
    templates: List<TaskTemplate>,
    onApply: (TaskTemplate) -> Unit,
    onManage: (() -> Unit)? = null,
) {
    Text(
        text = stringResource(R.string.templates_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 16.dp),
    ) {
        items(templates, key = { it.id }) { template ->
            FilterChip(
                selected = false,
                onClick = { onApply(template) },
                label = { Text(template.name) },
            )
        }
        if (onManage != null) {
            item(key = "manage_templates") {
                FilterChip(
                    selected = false,
                    onClick = onManage,
                    label = { Text(stringResource(R.string.templates_manage)) },
                )
            }
        }
    }
}

@Composable
internal fun AddTaskKindSection(
    state: AddTaskEditorState,
    isEditing: Boolean,
) {
    Text(
        text = stringResource(R.string.kind_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 16.dp),
    ) {
        LifeItemKind.entries.forEach { kind ->
            FilterChip(
                selected = state.itemKind == kind,
                onClick = { state.itemKind = kind },
                enabled = !isEditing,
                label = { Text(kindLabel(kind)) },
            )
        }
    }
    if (state.itemKind == LifeItemKind.HABIT) {
        AddTaskHabitFields(state = state)
    }
}

@Composable
private fun kindLabel(kind: LifeItemKind): String {
    return when (kind) {
        LifeItemKind.TASK -> stringResource(R.string.kind_task)
        LifeItemKind.HABIT -> stringResource(R.string.kind_habit)
        LifeItemKind.EVENT -> stringResource(R.string.kind_event)
        LifeItemKind.NOTE -> stringResource(R.string.kind_note)
        LifeItemKind.REMINDER -> stringResource(R.string.kind_reminder)
    }
}

@Composable
private fun AddTaskHabitFields(state: AddTaskEditorState) {
    OutlinedTextField(
        value = state.habitTargetPerDay.takeIf { it > 0 }?.toString().orEmpty(),
        onValueChange = { value ->
            if (value.isEmpty()) state.habitTargetPerDay = 0
            value.toIntOrNull()?.takeIf { it > 0 }?.let { state.habitTargetPerDay = it }
        },
        label = { Text(stringResource(R.string.habit_target_label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HabitUnit.entries.forEach { unit ->
            FilterChip(
                selected = state.habitUnit == unit.name,
                onClick = { state.habitUnit = unit.name },
                label = { Text(stringResource(unit.labelRes)) },
            )
        }
    }
    Text(
        text = stringResource(R.string.habit_week_target_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 16.dp),
    ) {
        FilterChip(
            selected = state.habitTargetPerWeek == 0,
            onClick = { state.habitTargetPerWeek = 0 },
            label = { Text(stringResource(R.string.habit_week_target_none)) },
        )
        listOf(3, 4, 5, 6, 7).forEach { target ->
            FilterChip(
                selected = state.habitTargetPerWeek == target,
                onClick = { state.habitTargetPerWeek = target },
                label = { Text(target.toString()) },
            )
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.medication_toggle),
            modifier = Modifier.weight(1f),
            fontSize = 16.sp,
        )
        Switch(
            checked = state.isMedication,
            onCheckedChange = { state.isMedication = it },
        )
    }
    if (state.isMedication) {
        OutlinedTextField(
            value = state.doseLabel,
            onValueChange = { state.doseLabel = it },
            label = { Text(stringResource(R.string.medication_dose_label)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            singleLine = true,
        )
        OutlinedTextField(
            value = state.doseWindowMinutesText,
            onValueChange = { state.doseWindowMinutesText = it.filter { ch -> ch.isDigit() } },
            label = { Text(stringResource(R.string.medication_dose_window_label)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            singleLine = true,
        )
        Text(
            text = stringResource(R.string.medication_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}

@Composable
internal fun AddTaskTitleFields(state: AddTaskEditorState) {
    OutlinedTextField(
        value = state.taskItem,
        onValueChange = { state.taskItem = it },
        label = { Text(stringResource(R.string.task_item_label)) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
    )
    OutlinedTextField(
        value = state.description,
        onValueChange = { state.description = it },
        label = { Text(stringResource(R.string.task_description_label)) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        minLines = 2,
    )
}

@Composable
internal fun AddTaskDurationField(state: AddTaskEditorState) {
    OutlinedTextField(
        value = state.estimatedMinutesText,
        onValueChange = { input ->
            val digits = input.filter(Char::isDigit)
            if (state.itemKind != LifeItemKind.EVENT) {
                state.estimatedMinutesText = digits.take(3)
            } else if (digits.isEmpty() || digits.toIntOrNull() != null) {
                state.estimatedMinutesText = digits
            }
        },
        label = { Text(stringResource(R.string.estimated_minutes_label)) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
    )
}

@Composable
internal fun AddTaskEffortSection(state: AddTaskEditorState) {
    if (state.itemKind != LifeItemKind.EVENT) AddTaskDurationField(state)
    Text(
        text = stringResource(R.string.energy_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 16.dp),
    ) {
        FilterChip(
            selected = state.contextTag == null,
            onClick = { state.contextTag = null },
            label = { Text(stringResource(R.string.energy_none)) },
        )
        FilterChip(
            selected = state.contextTag == ContextTags.ENERGY_LOW,
            onClick = { state.contextTag = ContextTags.ENERGY_LOW },
            label = { Text(stringResource(R.string.energy_low)) },
        )
        FilterChip(
            selected = state.contextTag == ContextTags.ENERGY_MEDIUM,
            onClick = { state.contextTag = ContextTags.ENERGY_MEDIUM },
            label = { Text(stringResource(R.string.energy_medium)) },
        )
        FilterChip(
            selected = state.contextTag == ContextTags.ENERGY_HIGH,
            onClick = { state.contextTag = ContextTags.ENERGY_HIGH },
            label = { Text(stringResource(R.string.energy_high)) },
        )
    }
}

@Composable
internal fun AddTaskTagsSection(state: AddTaskEditorState) {
    Text(
        text = stringResource(R.string.tags_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    if (state.tags.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            state.tags.forEach { tag ->
                FilterChip(
                    selected = true,
                    onClick = {
                        state.tags = TaskTagRules.remove(state.tags, tag)
                    },
                    label = { Text(tag) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cancel),
                        )
                    },
                )
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = state.tagDraft,
            onValueChange = { state.tagDraft = it },
            label = { Text(stringResource(R.string.tags_hint)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = {
                state.tags = TaskTagRules.add(state.tags, state.tagDraft)
                state.tagDraft = ""
            },
            enabled = state.tagDraft.isNotBlank() &&
                state.tags.size < TaskTagRules.MAX_TAGS_PER_TASK,
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.tags_add),
            )
        }
    }
}

@Composable
internal fun AddTaskContextSection(
    state: AddTaskEditorState,
    places: List<Place>,
    preferences: UserPreferences,
) {
    Text(
        text = stringResource(R.string.context_trigger_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 12.dp),
    ) {
        FilterChip(
            selected = state.contextTrigger == ContextTriggerType.ARRIVE,
            onClick = { state.contextTrigger = ContextTriggerType.ARRIVE },
            label = { Text(stringResource(R.string.context_trigger_arrive)) },
        )
        FilterChip(
            selected = state.contextTrigger == ContextTriggerType.EXIT,
            onClick = { state.contextTrigger = ContextTriggerType.EXIT },
            label = { Text(stringResource(R.string.context_trigger_exit)) },
        )
        FilterChip(
            selected = state.contextTrigger == ContextTriggerType.WIFI,
            onClick = { state.contextTrigger = ContextTriggerType.WIFI },
            label = { Text(stringResource(R.string.context_trigger_wifi)) },
        )
        FilterChip(
            selected = state.contextTrigger == ContextTriggerType.BLUETOOTH,
            onClick = { state.contextTrigger = ContextTriggerType.BLUETOOTH },
            label = { Text(stringResource(R.string.context_trigger_bluetooth)) },
        )
    }
    when (state.contextTrigger) {
        ContextTriggerType.WIFI -> {
            OutlinedTextField(
                value = state.wifiSsid,
                onValueChange = { state.wifiSsid = it },
                label = { Text(stringResource(R.string.context_wifi_ssid_label)) },
                placeholder = { Text(stringResource(R.string.context_wifi_ssid_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
            )
        }
        ContextTriggerType.BLUETOOTH -> {
            if (preferences.locationRemindersEnabled) BluetoothReminderPermission()
            OutlinedTextField(
                value = state.bluetoothName,
                onValueChange = { state.bluetoothName = it },
                label = { Text(stringResource(R.string.context_bluetooth_name_label)) },
                placeholder = { Text(stringResource(R.string.context_bluetooth_name_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
            )
        }
        else -> {
            AddTaskPlacePicker(state = state, places = places, preferences = preferences)
            if (state.contextTrigger == ContextTriggerType.ARRIVE || state.contextTrigger == ContextTriggerType.EXIT) {
                LocationFallbackFields(state)
            }
        }
    }
    ContextReminderPolicyFields(state)
}

@Composable
private fun AddTaskPlacePicker(
    state: AddTaskEditorState,
    places: List<Place>,
    preferences: UserPreferences,
) {
    Text(
        text = stringResource(R.string.context_place_label),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    val placeChoices = places.ifEmpty {
        listOf(
            Place(
                key = SavedPlaceKeys.HOME,
                label = stringResource(R.string.context_place_home),
                kind = PlaceKind.HOME,
                latitude = preferences.homeLatitude,
                longitude = preferences.homeLongitude,
            ),
            Place(
                key = SavedPlaceKeys.WORK,
                label = stringResource(R.string.context_place_work),
                kind = PlaceKind.WORK,
                latitude = preferences.workLatitude,
                longitude = preferences.workLongitude,
            ),
        )
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        placeChoices.forEach { place ->
            FilterChip(
                selected = state.locationPlaceKey == place.key,
                onClick = { state.placeKey = place.key },
                enabled = placeChipEnabled(place, preferences),
                label = { Text(place.label) },
            )
        }
    }
    val selectedPlace = places.firstOrNull { it.key == state.locationPlaceKey }
    if (selectedPlaceMissing(selectedPlace, state.locationPlaceKey, preferences)) {
        Text(
            text = stringResource(R.string.context_place_missing),
            style = MaterialTheme.typography.bodySmall,
            color = if (state.contextReminderPolicy.locationFallbackAt == null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(bottom = 16.dp),
        )
    } else {
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
internal fun AddTaskSavedPlaceSection(state: AddTaskEditorState, places: List<Place>) {
    if (places.isEmpty() && state.placeKey == null) return
    Text(
        text = stringResource(R.string.context_place_label),
        style = MaterialTheme.typography.titleSmall,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.placeKey == null,
            onClick = { state.placeKey = null },
            label = { Text(stringResource(R.string.saved_place_none)) },
        )
        places.forEach { place ->
            FilterChip(
                selected = state.placeKey == place.key,
                onClick = { state.placeKey = place.key },
                label = { Text(place.label) },
            )
        }
    }
}

private fun placeChipEnabled(place: Place, preferences: UserPreferences): Boolean {
    return place.hasCoordinates ||
        ((place.key == SavedPlaceKeys.HOME) &&
            (preferences.homeLatitude != null) &&
            (preferences.homeLongitude != null)) ||
        ((place.key == SavedPlaceKeys.WORK) &&
            (preferences.workLatitude != null) &&
            (preferences.workLongitude != null))
}

private fun selectedPlaceMissing(
    selectedPlace: Place?,
    placeKey: String,
    preferences: UserPreferences,
): Boolean {
    return when {
        selectedPlace != null ->
            !selectedPlace.hasCoordinates &&
                !(
                    (selectedPlace.key == SavedPlaceKeys.HOME) &&
                        (preferences.homeLatitude != null) &&
                        (preferences.homeLongitude != null)
                    ) &&
                !(
                    (selectedPlace.key == SavedPlaceKeys.WORK) &&
                        (preferences.workLatitude != null) &&
                        (preferences.workLongitude != null)
                    )
        placeKey == SavedPlaceKeys.WORK ->
            (preferences.workLatitude == null) || (preferences.workLongitude == null)
        else ->
            (preferences.homeLatitude == null) || (preferences.homeLongitude == null)
    }
}

@Composable
internal fun AddTaskSubtasksSection(state: AddTaskEditorState) {
    Text(
        text = stringResource(R.string.subtasks_label),
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        state.subtasks.forEachIndexed { index, subtask ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = subtask.isCompleted,
                    onCheckedChange = { checked ->
                        state.subtasks = state.subtasks.toMutableList().also {
                            it[index] = subtask.copy(isCompleted = checked)
                        }
                    },
                )
                OutlinedTextField(
                    value = subtask.title,
                    onValueChange = { value ->
                        state.subtasks = state.subtasks.toMutableList().also {
                            it[index] = subtask.copy(title = value)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                IconButton(
                    onClick = {
                        state.subtasks = state.subtasks.toMutableList().also { it.removeAt(index) }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.delete),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.newSubtaskTitle,
                onValueChange = { state.newSubtaskTitle = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text(stringResource(R.string.subtask_hint)) },
            )
            IconButton(onClick = state::addSubtask) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_subtask),
                )
            }
        }
    }
}
