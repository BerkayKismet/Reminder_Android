package com.example.lifeos.ui.routine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifeos.R
import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.RoutineStepOutcome
import com.example.lifeos.ui.components.TodayToolChip
import java.time.LocalDate
import kotlinx.coroutines.delay

@Composable
internal fun PersonalRoutineEntry() {
    var open by rememberSaveable { mutableStateOf(false) }
    TodayToolChip(stringResource(R.string.personal_routines)) { open = true }
    if (open) PersonalRoutineDialog(onClose = { open = false })
}

@Composable
private fun PersonalRoutineDialog(
    onClose: () -> Unit,
    viewModel: PersonalRoutineViewModel = hiltViewModel(),
) {
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val write by viewModel.write.collectAsStateWithLifecycle()
    val today by produceState(LocalDate.now()) {
        while (true) {
            delay(1_000)
            value = LocalDate.now()
        }
    }
    var creating by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selected = routines?.firstOrNull { it.id == selectedId }
    val visibleRoutines = routines

    if (creating) {
        PersonalRoutineEditor(
            write = write,
            onCancel = {
                viewModel.clearError()
                creating = false
            },
            onSave = { routine -> viewModel.create(routine) { creating = false } },
        )
        return
    }

    fun closePage() {
        if (write.busy) return
        viewModel.clearError()
        if (selectedId != null) selectedId = null else onClose()
    }

    AlertDialog(
        onDismissRequest = ::closePage,
        title = { Text(selected?.name ?: stringResource(R.string.personal_routines)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    selected != null -> PersonalRoutineRun(selected, today, write) {
                        viewModel.advance(selected, today, it)
                    }
                    visibleRoutines == null -> Text(stringResource(R.string.personal_routine_loading))
                    visibleRoutines.isEmpty() -> Text(stringResource(R.string.personal_routine_empty))
                    else -> visibleRoutines.forEach { routine ->
                        OutlinedButton(
                            onClick = { selectedId = routine.id },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val count = routine.outcomesOn(today).size
                            Text(stringResource(R.string.personal_routine_list_item, routine.name, count, routine.steps.size))
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedId == null) {
                TextButton(onClick = { creating = true }) {
                    Text(stringResource(R.string.personal_routine_new))
                }
            } else {
                TextButton(onClick = ::closePage, enabled = !write.busy) {
                    Text(stringResource(R.string.personal_routine_back))
                }
            }
        },
        dismissButton = {
            if (selectedId == null) {
                TextButton(onClick = ::closePage) { Text(stringResource(R.string.personal_routine_close)) }
            }
        },
    )
}

@Composable
private fun PersonalRoutineRun(
    routine: PersonalRoutine,
    date: LocalDate,
    write: RoutineWriteState,
    onAdvance: (RoutineStepOutcome) -> Unit,
) {
    val outcomes = routine.outcomesOn(date)
    val next = outcomes.size
    routine.steps.forEachIndexed { index, step ->
        val status = when (outcomes.getOrNull(index)) {
            RoutineStepOutcome.COMPLETED -> R.string.personal_routine_completed
            RoutineStepOutcome.SKIPPED -> R.string.personal_routine_skipped
            null -> if (index == next) R.string.personal_routine_current else R.string.personal_routine_waiting
        }
        Text(
            stringResource(R.string.personal_routine_step_status, step.title, step.minutes, stringResource(status)),
            style = if (index == next) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
        )
    }
    if (next == routine.steps.size) {
        Text(stringResource(R.string.personal_routine_day_done))
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onAdvance(RoutineStepOutcome.COMPLETED) }, enabled = !write.busy) {
                Text(stringResource(R.string.personal_routine_complete))
            }
            TextButton(onClick = { onAdvance(RoutineStepOutcome.SKIPPED) }, enabled = !write.busy) {
                Text(stringResource(R.string.personal_routine_skip))
            }
        }
    }
    if (write.failed) PersonalRoutineWriteError()
}

@Composable
internal fun PersonalRoutineWriteError() {
    Text(stringResource(R.string.personal_routine_save_error), color = MaterialTheme.colorScheme.error)
}
