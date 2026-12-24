package com.example.lifeos.ui

import com.example.lifeos.domain.WeeklyDistributionPlanner
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.repository.WeeklyDistributionRepository
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Geciken görevleri haftaya dağıtma. State `null` ise akış kapalıdır. */
internal class WeeklyDistributionController(
    private val taskRepository: TaskRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val distributionRepository: WeeklyDistributionRepository,
    private val scope: CoroutineScope,
    private val dailyCapacityMinutes: () -> Int,
    private val onApplied: (List<Task>) -> Unit,
) {
    private val mutableState = MutableStateFlow<WeeklyDistributionState?>(null)
    val state: StateFlow<WeeklyDistributionState?> = mutableState.asStateFlow()

    fun openWeeklyDistribution() = mutableState.update { it ?: WeeklyDistributionState() }

    fun closeWeeklyDistribution() = mutableState.update { if (it?.busy == true) it else null }

    fun editWeeklyDistribution() = mutableState.update {
        if (it?.busy == false) WeeklyDistributionState() else it
    }

    fun previewWeeklyDistribution(ids: Set<Long>) {
        val current = state.value ?: return
        if (current.busy || ids.isEmpty()) return
        mutableState.value = WeeklyDistributionState(busy = true)
        scope.launch {
            try {
                val tasks = taskRepository.getAllTasks()
                val now = LocalDateTime.now()
                val stillEligible = tasks.count {
                    it.id in ids && WeeklyDistributionPlanner.canDistribute(it, now.toLocalDate())
                }
                if (stillEligible != ids.size) {
                    mutableState.value = WeeklyDistributionState(error = WeeklyDistributionState.Error.STALE)
                } else {
                    val preview = WeeklyDistributionPlanner.preview(
                        tasks, ids, now, dailyCapacityMinutes(),
                        userPreferencesRepository.preferencesFlow.first().workAvailability,
                    )
                    mutableState.value = WeeklyDistributionState(preview = preview)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = WeeklyDistributionState(error = WeeklyDistributionState.Error.RETRY)
            }
        }
    }

    fun applyWeeklyDistribution() {
        val current = state.value ?: return
        val preview = current.preview ?: return
        if (current.busy || preview.placements.isEmpty()) return
        if (preview.dailyCapacityMinutes != dailyCapacityMinutes()) {
            mutableState.value = WeeklyDistributionState(error = WeeklyDistributionState.Error.STALE)
            return
        }
        mutableState.value = current.copy(busy = true, error = null)
        scope.launch {
            val updated = try {
                distributionRepository.apply(preview)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = current.copy(error = WeeklyDistributionState.Error.RETRY)
                return@launch
            }
            if (updated == null) {
                mutableState.value = WeeklyDistributionState(error = WeeklyDistributionState.Error.STALE)
            } else {
                mutableState.value = null
                onApplied(updated)
            }
        }
    }
}
