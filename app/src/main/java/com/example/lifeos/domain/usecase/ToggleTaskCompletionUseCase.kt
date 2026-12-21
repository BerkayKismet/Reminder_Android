package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class ToggleCompletionResult(
    val task: Task?,
    val isCompleted: Boolean,
    /** Tamamlanmaya çalışırken engelleyen açık görev (uyarı için). */
    val blockingTask: Task? = null,
    val successor: Task? = null,
    val removedSuccessorId: Long? = null,
    val reopenConflict: Boolean = false,
) {
    val isBlocked: Boolean get() = blockingTask != null
}

class ToggleTaskCompletionUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    /**
     * @param forceBlocked true ise [Task.blockedByTaskId] açık olsa da tamamlar.
     */
    suspend operator fun invoke(
        taskId: Long,
        isCompleted: Boolean,
        forceBlocked: Boolean = false,
        completedOn: LocalDate = LocalDate.now(),
    ): ToggleCompletionResult = taskRepository.withTaskTransaction {
        val existing = taskRepository.getTaskById(taskId)
            ?: return@withTaskTransaction ToggleCompletionResult(task = null, isCompleted = isCompleted)

        if (isCompleted && !forceBlocked) {
            val blockerId = existing.blockedByTaskId
            if (blockerId != null) {
                val blocker = taskRepository.getTaskById(blockerId)
                if (blocker != null && !blocker.isCompleted && !blocker.isArchived) {
                    return@withTaskTransaction ToggleCompletionResult(
                        task = existing,
                        isCompleted = false,
                        blockingTask = blocker,
                    )
                }
            }
        }

        val updated = if (existing.subtasks.isEmpty()) {
            existing.copy(isCompleted = isCompleted)
        } else {
            existing.copy(
                isCompleted = isCompleted,
                subtasks = existing.subtasks.map { it.copy(isCompleted = isCompleted) },
            )
        }
        taskRepository.persistCompletion(existing, updated, completedOn)
    }
}

// Call inside the task transaction that read the current completion state.
internal suspend fun TaskRepository.persistCompletion(
    existing: Task,
    updated: Task,
    completedOn: LocalDate,
): ToggleCompletionResult {
    val options = existing.repeatOptions
    val previousSuccessor = options.completionSuccessorId
    var successor: Task? = null
    var removedSuccessorId: Long? = null
    if (existing.isCompleted && !updated.isCompleted && previousSuccessor != null) {
        val next = getTaskById(previousSuccessor)
        if (next != null) {
            if (next.isCompleted || next.isArchived || next.isSkipped || next.seriesId != null ||
                next.loggedMinutes > 0 || next.subtasks.any { it.isCompleted } ||
                !discardGeneratedSuccessor(next)
            ) {
                return ToggleCompletionResult(existing, isCompleted = true, reopenConflict = true)
            }
            removedSuccessorId = next.id
        }
    } else if (!existing.isCompleted && updated.isCompleted &&
        existing.isRepeating && existing.repeatType == RepeatType.AFTER_COMPLETION &&
        existing.date != null && !existing.isInTrash && !existing.isArchived && !existing.isSkipped
    ) {
        val nextDate = completedOn.plusDays(existing.repeatInterval.coerceAtLeast(1).toLong())
        val remaining = options.totalOccurrences?.minus(1)
        if (remaining != 0 && (options.endDate == null || nextDate <= options.endDate)) {
            successor = insertTask(
                existing.copy(
                    id = 0,
                    icsEventKey = null,
                    date = nextDate,
                    deadlineDate = null,
                    createdAt = System.currentTimeMillis(),
                    manualOrder = nextManualOrder(nextDate),
                    loggedMinutes = 0,
                    rescheduleCount = 0,
                    repeatOptions = options.withoutTemplateSchedule().copy(
                        totalOccurrences = remaining,
                        completionSuccessorId = null,
                    ),
                    seriesId = null,
                    subtasks = existing.subtasks.map {
                        it.copy(id = UUID.randomUUID().toString(), isCompleted = false)
                    },
                ),
            )
            check(successor.id > 0)
        }
    }
    val saved = updated.copy(
        repeatOptions = options.copy(
            completionSuccessorId = if (updated.isCompleted) successor?.id ?: previousSuccessor else null,
        ),
    )
    updateTask(saved)
    return ToggleCompletionResult(
        task = saved,
        isCompleted = saved.isCompleted,
        successor = successor,
        removedSuccessorId = removedSuccessorId,
    )
}
