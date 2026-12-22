package com.example.lifeos.ui.routine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.BuiltInRoutines
import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.PersonalRoutineStep

private data class RoutineStepInput(val title: String = "", val minutes: String = "5")

private val stepInputsSaver = listSaver<List<RoutineStepInput>, String>(
    save = { steps -> steps.flatMap { listOf(it.title, it.minutes) } },
    restore = { values -> values.chunked(2).map { (title, minutes) -> RoutineStepInput(title, minutes) } },
)

@Composable
internal fun PersonalRoutineEditor(
    write: RoutineWriteState,
    onCancel: () -> Unit,
    onSave: (PersonalRoutine) -> Unit,
) {
    var started by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var steps by rememberSaveable(stateSaver = stepInputsSaver) {
        mutableStateOf(listOf(RoutineStepInput()))
    }
    val valid = name.isNotBlank() && steps.isNotEmpty() && steps.all {
        it.title.isNotBlank() && (it.minutes.toIntOrNull() ?: 0) > 0
    }

    fun moveStep(from: Int, to: Int) {
        steps = steps.toMutableList().apply { add(to, removeAt(from)) }
    }

    AlertDialog(
        onDismissRequest = { if (!write.busy) onCancel() },
        title = { Text(stringResource(R.string.personal_routine_new)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!started) {
                    TextButton(onClick = { started = true }) {
                        Text(stringResource(R.string.personal_routine_blank))
                    }
                    BuiltInRoutines.all.forEach { template ->
                        TextButton(onClick = {
                            name = template.name
                            steps = template.items.map { RoutineStepInput(title = it.title) }
                            started = true
                        }) {
                            Text(template.name)
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.personal_routine_name)) },
                        enabled = !write.busy,
                        singleLine = true,
                    )
                    steps.forEachIndexed { index, step ->
                        HorizontalDivider()
                        RoutineStepFields(
                            index = index,
                            step = step,
                            enabled = !write.busy,
                            canMoveDown = index < steps.lastIndex,
                            onChange = { updated -> steps = steps.toMutableList().apply { set(index, updated) } },
                            onMove = { to -> moveStep(index, to) },
                            onRemove = { steps = steps.toMutableList().apply { removeAt(index) } },
                        )
                    }
                    TextButton(onClick = { steps = steps + RoutineStepInput() }, enabled = !write.busy) {
                        Text(stringResource(R.string.personal_routine_add_step))
                    }
                    if (write.failed) PersonalRoutineWriteError()
                }
            }
        },
        confirmButton = {
            if (started) {
                TextButton(
                    onClick = {
                        onSave(PersonalRoutine(
                            name = name.trim(),
                            steps = steps.map { PersonalRoutineStep(it.title.trim(), it.minutes.toInt()) },
                        ))
                    },
                    enabled = valid && !write.busy,
                ) {
                    Text(stringResource(R.string.personal_routine_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !write.busy) {
                Text(stringResource(R.string.personal_routine_cancel))
            }
        },
    )
}

@Composable
private fun RoutineStepFields(
    index: Int,
    step: RoutineStepInput,
    enabled: Boolean,
    canMoveDown: Boolean,
    onChange: (RoutineStepInput) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    OutlinedTextField(
        value = step.title,
        onValueChange = { onChange(step.copy(title = it)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.personal_routine_step_name, index + 1)) },
        singleLine = true,
        enabled = enabled,
    )
    OutlinedTextField(
        value = step.minutes,
        onValueChange = { onChange(step.copy(minutes = it)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.personal_routine_minutes)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        isError = step.minutes.isNotEmpty() && (step.minutes.toIntOrNull() ?: 0) <= 0,
        singleLine = true,
        enabled = enabled,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (index > 0) {
            TextButton(onClick = { onMove(index - 1) }, enabled = enabled) {
                Text(stringResource(R.string.personal_routine_up))
            }
        }
        if (canMoveDown) {
            TextButton(onClick = { onMove(index + 1) }, enabled = enabled) {
                Text(stringResource(R.string.personal_routine_down))
            }
        }
        TextButton(onClick = onRemove, enabled = enabled) {
            Text(stringResource(R.string.personal_routine_remove))
        }
    }
}
