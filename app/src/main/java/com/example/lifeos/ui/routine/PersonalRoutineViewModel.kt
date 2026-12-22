package com.example.lifeos.ui.routine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.RoutineStepOutcome
import com.example.lifeos.domain.repository.PersonalRoutineRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class RoutineWriteState(val busy: Boolean = false, val failed: Boolean = false)

@HiltViewModel
internal class PersonalRoutineViewModel @Inject constructor(
    private val repository: PersonalRoutineRepository,
) : ViewModel() {
    val routines = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val writeState = MutableStateFlow(RoutineWriteState())
    val write = writeState.asStateFlow()

    fun clearError() {
        if (!writeState.value.busy) writeState.value = RoutineWriteState()
    }

    fun create(routine: PersonalRoutine, onSaved: () -> Unit) = submit {
        repository.create(routine)
        onSaved()
        true
    }

    fun advance(routine: PersonalRoutine, date: LocalDate, outcome: RoutineStepOutcome) = submit {
        date == LocalDate.now() && repository.advance(routine, date, outcome)
    }

    private fun submit(action: suspend () -> Boolean) {
        if (writeState.value.busy) return
        writeState.value = RoutineWriteState(busy = true)
        viewModelScope.launch {
            var failed = false
            try {
                failed = !action()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                failed = true
            } finally {
                writeState.value = RoutineWriteState(failed = failed)
            }
        }
    }
}
