package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

data class ToggleSubTaskResult(
    val task: Task?,
    val blockingTasks: List<Task> = emptyList(),
    val completion: ToggleCompletionResult? = null,
) {
    val isBlocked: Boolean get() = blockingTasks.isNotEmpty()
}

class ToggleSubTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository
) {
    suspend operator fun invoke(
        taskId: Long,
        subTaskId: String,
        isCompleted: Boolean,
        completedOn: LocalDate = LocalDate.now(),
    ): ToggleSubTaskResult = taskRepository.withTaskTransaction {
        val task = taskRepository.getTaskById(taskId) ?: return@withTaskTransaction ToggleSubTaskResult(null)
        val updatedSubtasks = task.subtasks.map { subtask ->
            if (subtask.id == subTaskId) subtask.copy(isCompleted = isCompleted) else subtask
        }
        val allDone = updatedSubtasks.isNotEmpty() && updatedSubtasks.all { it.isCompleted }
        if (allDone) {
            val blockers = taskRepository.openPrerequisites(task)
            if (blockers.isNotEmpty()) {
                val updated = task.copy(subtasks = updatedSubtasks, isCompleted = false)
                taskRepository.updateTask(updated)
                return@withTaskTransaction ToggleSubTaskResult(task = updated, blockingTasks = blockers)
            }
        }
        val updated = task.copy(
            subtasks = updatedSubtasks,
            isCompleted = allDone,
        )
        val completion = taskRepository.persistCompletion(task, updated, completedOn)
        ToggleSubTaskResult(completion.task, completion = completion)
    }
}
