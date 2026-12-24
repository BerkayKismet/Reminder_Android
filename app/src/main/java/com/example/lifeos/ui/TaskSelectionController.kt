package com.example.lifeos.ui

import com.example.lifeos.domain.TimeBlockPlanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal data class TaskSelectionState(
    val selectionMode: Boolean = false,
    val selectedTaskIds: Set<Long> = emptySet(),
)

/** Görev listelerindeki çoklu seçim. */
internal class TaskSelectionController {
    private val mutableState = MutableStateFlow(TaskSelectionState())
    val state: StateFlow<TaskSelectionState> = mutableState.asStateFlow()
    val selectedTaskIds: Set<Long> get() = state.value.selectedTaskIds

    fun enterSelectionMode(taskId: Long?) {
        mutableState.update { current ->
            TaskSelectionState(
                selectionMode = true,
                selectedTaskIds = taskId?.let { setOf(it) } ?: current.selectedTaskIds,
            )
        }
    }

    fun exitSelectionMode() {
        mutableState.value = TaskSelectionState()
    }

    fun toggleTaskSelection(taskId: Long) {
        mutableState.update { current ->
            val next = if (current.selectedTaskIds.contains(taskId)) {
                current.selectedTaskIds - taskId
            } else {
                current.selectedTaskIds + taskId
            }
            TaskSelectionState(selectionMode = true, selectedTaskIds = next)
        }
    }

    fun selectAllVisibleTasks(state: TaskUiState) {
        val visibleIds = when (state.homeTab) {
            HomeTab.TODAY -> {
                state.todayHub.overdueTasks.map { it.id } +
                    state.todayHub.todayTasks.map { it.id } +
                    state.todayHub.todayEvents.map { it.id } +
                    state.todayHub.inboxNotes.map { it.id } +
                    state.todayHub.contextReminders.map { it.id }
            }
            HomeTab.AREAS -> state.activeTasks.map { it.id }
            HomeTab.CALENDAR -> when (state.planPane) {
                PlanPane.CALENDAR -> state.filteredTasks.map { it.id }
                PlanPane.WEEK -> {
                    val tasks = state.filteredWeekTasks
                    TimeBlockPlanner.weekDates(state.selectedDate).flatMap { day ->
                        TimeBlockPlanner.blocksForDay(tasks, day).map { it.task.id } +
                            TimeBlockPlanner.allDayEventsForDay(tasks, day).map { it.id }
                    }
                }
                PlanPane.AGENDA -> {
                    (state.filteredOverdueTasks + state.filteredUpcomingTasks).map { it.id }
                }
            }
            HomeTab.MORE -> emptyList()
        }.toSet()
        mutableState.value = TaskSelectionState(selectionMode = true, selectedTaskIds = visibleIds)
    }

    fun clearTaskSelection() {
        mutableState.update { it.copy(selectedTaskIds = emptySet()) }
    }

    /** Kısmi hatada başarısız kayıtları seçili tutar. */
    fun applyWriteOutcome(outcome: TaskWriteOutcome) {
        val retainIds = outcome.retainSelectionIds
        when {
            retainIds != null ->
                mutableState.value = TaskSelectionState(selectionMode = true, selectedTaskIds = retainIds)
            outcome.exitSelection -> exitSelectionMode()
        }
    }
}
