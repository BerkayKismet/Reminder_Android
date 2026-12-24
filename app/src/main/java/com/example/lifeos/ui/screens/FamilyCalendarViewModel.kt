package com.example.lifeos.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.R
import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.model.FamilyCalendarResponse
import com.example.lifeos.domain.repository.FamilyCalendarRepository
import com.example.lifeos.domain.usecase.GetFamilyBusyTimesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class FamilyCalendarState(
    val day: FamilyCalendarDay? = null,
    val sharingId: String? = null,
    val candidates: List<BusyMinutes> = emptyList(),
    val responses: List<FamilyCalendarResponse> = emptyList(),
    val busy: Boolean = false,
    val message: Int? = null,
)

@HiltViewModel
class FamilyCalendarViewModel @Inject constructor(
    private val calendar: FamilyCalendarRepository,
    private val busyTimes: GetFamilyBusyTimesUseCase,
) : ViewModel() {
    private data class Draft(
        val listId: Long,
        val sharingId: String,
        val day: FamilyCalendarDay,
        val member: String,
        val selected: List<BusyMinutes>,
    )

    private val mutableState = MutableStateFlow(FamilyCalendarState())
    internal val state = mutableState.asStateFlow()
    private var job: Job? = null
    private var operationId = 0L
    private var draft: Draft? = null

    internal fun load(listId: Long, sharingId: String, day: FamilyCalendarDay) {
        job?.cancel()
        mutableState.value = FamilyCalendarState(day = day, sharingId = sharingId)
        operate(R.string.family_calendar_load_failed) {
            val responses = calendar.responses(listId, day)
            val candidates = busyTimes(day)
            mutableState.update { it.copy(candidates = candidates, responses = responses) }
        }
    }

    internal fun prepare(
        listId: Long,
        sharingId: String,
        day: FamilyCalendarDay,
        member: String,
        selected: List<BusyMinutes>,
    ) {
        draft = Draft(listId, sharingId, day, member, selected)
    }

    internal fun close() {
        ++operationId
        job?.cancel()
        draft = null
        mutableState.value = FamilyCalendarState()
    }

    fun save(uri: String?) {
        val export = draft ?: return
        draft = null
        if (uri == null) return
        operate(R.string.family_calendar_save_failed) {
            calendar.send(export.listId, export.sharingId, export.day, export.member, export.selected, uri)
            refresh(export.listId, export.day, R.string.family_calendar_saved)
        }
    }

    internal fun open(listId: Long, day: FamilyCalendarDay, uri: String) =
        operate(R.string.family_calendar_open_failed) {
            val updated = calendar.receive(listId, day, uri)
            refresh(listId, day, if (updated) R.string.family_calendar_received else R.string.family_calendar_older)
        }

    private suspend fun refresh(listId: Long, day: FamilyCalendarDay, message: Int) {
        val responses = calendar.responses(listId, day)
        mutableState.update { it.copy(responses = responses, message = message) }
    }

    private fun operate(error: Int, action: suspend () -> Unit) {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true, message = null) }
        val operation = ++operationId
        job = viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.update { it.copy(message = error) }
            } finally {
                if (operation == operationId) mutableState.update { it.copy(busy = false) }
            }
        }
    }
}
