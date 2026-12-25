package com.example.lifeos.ui.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.usecase.DeleteTaskUseCase
import com.example.lifeos.ui.SessionRefresh
import com.example.lifeos.ui.SessionRefreshKind
import com.example.lifeos.ui.TaskScheduleSync
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import com.example.lifeos.ui.runCatchingCancellable
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class TrashViewModel @Inject constructor(
    taskRepository: TaskRepository,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val schedule: TaskScheduleSync,
    private val sessionRefresh: SessionRefresh,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    val trashedTasks: StateFlow<List<Task>> = taskRepository.observeTrashedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val _ = runCatchingCancellable { deleteTaskUseCase.purgeExpired() }
        }
    }

    fun restore(task: Task) {
        viewModelScope.launch {
            val restored = deleteTaskUseCase.restoreFromTrash(task.id) ?: return@launch
            schedule.reschedule(
                listOf(restored).filter {
                    it.hasNotification && !it.isCompleted && !it.isArchived && !it.isSkipped
                },
            )
            if (restored.hasContextTrigger) {
                schedule.syncGeofences()
            }
            sessionRefresh.request(SessionRefreshKind.TASKS)
            userMessageCenter.show(TaskUserMessage.TaskRestored)
        }
    }

    fun purge(task: Task) {
        viewModelScope.launch {
            val ids = deleteTaskUseCase.purgeFromTrash(task)
            schedule.cancelAll(ids)
            schedule.cancelGeofences(ids)
            sessionRefresh.request(SessionRefreshKind.TASKS)
            userMessageCenter.show(TaskUserMessage.TaskDeleted(count = ids.size.coerceAtLeast(1)))
        }
    }
}
