package com.example.lifeos.ui

import com.example.lifeos.domain.DayRecoveryPlanner
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.TodayFocusRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.repository.WeeklyDistributionRepository
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Çakışan bir günü toparlama. State `null` ise akış kapalıdır. */
internal class DayRecoveryController(
    private val taskRepository: TaskRepository,
    private val todayFocusRepository: TodayFocusRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val distributionRepository: WeeklyDistributionRepository,
    private val scope: CoroutineScope,
    private val dailyCapacityMinutes: () -> Int,
    private val onApplied: (List<Task>) -> Unit,
) {
    private val mutableState = MutableStateFlow<DayRecoveryState?>(null)
    val state: StateFlow<DayRecoveryState?> = mutableState.asStateFlow()

    fun openDayRecovery(date: LocalDate) {
        if (state.value == null && date >= LocalDate.now()) {
            mutableState.value = DayRecoveryState(date)
            refreshDayRecovery()
        }
    }

    fun closeDayRecovery() = mutableState.update { if (it?.busy == true) it else null }

    fun toggleDayRecoveryTask(id: Long) {
        val current = state.value ?: return
        val candidate = current.preview?.candidates?.firstOrNull { it.task.id == id } ?: return
        if (current.busy || candidate.pinned || candidate.prerequisites.isNotEmpty()) return
        val selected = if (id in current.selectedIds) current.selectedIds - id else current.selectedIds + id
        mutableState.value = current.copy(selectedIds = selected)
    }

    fun refreshDayRecovery() {
        val current = state.value ?: return
        if (current.busy) return
        mutableState.value = current.copy(busy = true, failed = false)
        scope.launch {
            try {
                val tasks = taskRepository.getAllTasks()
                val pins = todayFocusRepository.observePinnedIds(current.date).first().toSet()
                val availability = userPreferencesRepository.preferencesFlow.first().workAvailability
                val capacity = dailyCapacityMinutes()
                val preview = withContext(Dispatchers.Default) {
                    DayRecoveryPlanner.preview(
                        tasks, current.date, current.selectedIds, pins, LocalDateTime.now(), capacity, availability,
                    )
                }
                mutableState.value = current.copy(preview = preview, stale = false, failed = false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = current.copy(failed = true)
            }
        }
    }

    fun applyDayRecovery() {
        val current = state.value ?: return
        val preview = current.preview ?: return
        if (current.busy || current.stale || preview.placements.isEmpty() ||
            preview.selectedIds != current.selectedIds
        ) return
        if (preview.dailyCapacityMinutes != dailyCapacityMinutes()) {
            mutableState.value = current.copy(stale = true)
            return
        }
        mutableState.value = current.copy(busy = true, failed = false)
        scope.launch {
            val updated = try {
                distributionRepository.applyDayRecovery(preview)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = current.copy(failed = true)
                return@launch
            }
            if (updated == null) {
                mutableState.value = current.copy(stale = true, failed = false)
            } else {
                mutableState.value = null
                onApplied(updated)
            }
        }
    }
}
