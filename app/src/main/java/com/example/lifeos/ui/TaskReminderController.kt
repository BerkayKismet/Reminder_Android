package com.example.lifeos.ui

import androidx.lifecycle.SavedStateHandle
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskReminderStatus
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.notification.AlarmScheduleResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Tek seferlik hatırlatıcı diyaloğu. Açık görev süreç ölümünde [SavedStateHandle] ile korunur. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TaskReminderController(
    private val taskRepository: TaskRepository,
    private val savedStateHandle: SavedStateHandle,
    private val scope: CoroutineScope,
    observeReminder: (Task) -> Flow<TaskReminderStatus?>,
    private val scheduleReminder: (Task, Long) -> AlarmScheduleResult,
) {
    val taskId: StateFlow<Long?> = savedStateHandle.getStateFlow(TASK_ID_KEY, null)
    val status: StateFlow<Pair<Long?, TaskReminderStatus?>?> = taskId.flatMapLatest { id ->
        flow<Pair<Long?, TaskReminderStatus?>> {
            val task = id?.let { taskRepository.getTaskById(it) }
            emit(id to null)
            if (task != null) emitAll(observeReminder(task).map { id to it })
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    private val mutableError = MutableStateFlow<AlarmScheduleResult?>(null)
    val error: StateFlow<AlarmScheduleResult?> = mutableError.asStateFlow()
    private val mutableSaving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = mutableSaving.asStateFlow()

    fun setReminder(millis: Long) {
        val id = taskId.value ?: return
        if (!mutableSaving.compareAndSet(expect = false, update = true)) return
        scope.launch {
            try {
                val task = taskRepository.getTaskById(id)
                val result = if (task == null) {
                    AlarmScheduleResult.Skipped
                } else {
                    scheduleReminder(task, millis)
                }
                if (taskId.value == id) {
                    mutableError.value = result.takeUnless { it == AlarmScheduleResult.Scheduled }
                }
            } finally {
                mutableSaving.value = false
            }
        }
    }

    fun setReminderDialog(taskId: Long?) {
        mutableError.value = null
        savedStateHandle[TASK_ID_KEY] = taskId
    }

    private companion object {
        const val TASK_ID_KEY = "reminderTaskId"
    }
}
