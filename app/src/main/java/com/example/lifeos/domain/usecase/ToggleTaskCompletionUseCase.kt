package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.ProjectTaskColumn
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SharedCompletion
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class ToggleCompletionResult(
    val task: Task?,
    val isCompleted: Boolean,
    val blockingTasks: List<Task> = emptyList(),
    val successor: Task? = null,
    val removedSuccessorId: Long? = null,
    val reopenConflict: Boolean = false,
) {
    val isBlocked: Boolean get() = blockingTasks.isNotEmpty()
}

data class ProjectTaskMoveResult(
    val previous: Task,
    val completion: ToggleCompletionResult,
    val cancelFollowUp: Boolean = false,
)

class ToggleTaskCompletionUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    /**
     * @param forceBlocked Açık önkoşullar varken tamamlamaya izin verir.
     */
    suspend operator fun invoke(
        taskId: Long,
        isCompleted: Boolean,
        forceBlocked: Boolean = false,
        completedOn: LocalDate = LocalDate.now(),
        completedBy: String? = null,
    ): ToggleCompletionResult = taskRepository.withTaskTransaction {
        val existing = taskRepository.getTaskById(taskId)
            ?: return@withTaskTransaction ToggleCompletionResult(task = null, isCompleted = isCompleted)

        changeCompletion(existing, isCompleted, forceBlocked, completedOn, completedBy)
    }

    suspend fun moveProjectTask(
        projectId: Long,
        taskId: Long,
        column: ProjectTaskColumn,
        resolveResponse: Boolean,
    ): ProjectTaskMoveResult? = taskRepository.withTaskTransaction {
        val existing = taskRepository.getTaskById(taskId)
            ?.takeIf { it.projectId == projectId && ProjectTaskColumn.contains(it) }
            ?: return@withTaskTransaction null
        if (resolveResponse && !ProjectTaskColumn.isWaitingForPerson(existing)) {
            return@withTaskTransaction null
        }

        val isCompleted = column == ProjectTaskColumn.DONE
        val cancelFollowUp = resolveResponse && ProjectTaskColumn.hasFollowUp(existing)
        val updated = existing.copy(
            gtdStatus = column.status ?: existing.gtdStatus,
            hasNotification = existing.hasNotification && !cancelFollowUp,
        )
        val result = if (isCompleted == existing.isCompleted) {
            if (updated != existing) taskRepository.updateTask(updated)
            ToggleCompletionResult(updated, isCompleted)
        } else {
            changeCompletion(updated, isCompleted, forceBlocked = false, completedOn = LocalDate.now())
        }
        ProjectTaskMoveResult(existing, result, cancelFollowUp)
    }

    private suspend fun changeCompletion(
        existing: Task,
        isCompleted: Boolean,
        forceBlocked: Boolean,
        completedOn: LocalDate,
        completedBy: String? = null,
    ): ToggleCompletionResult {
        if (isCompleted && !forceBlocked) {
            val blockers = taskRepository.openPrerequisites(existing)
            if (blockers.isNotEmpty()) {
                return ToggleCompletionResult(task = existing, isCompleted = false, blockingTasks = blockers)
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
        return taskRepository.persistCompletion(existing, updated, completedOn, completedBy)
    }
}

// Call inside the task transaction that read the current completion state.
internal suspend fun TaskRepository.persistCompletion(
    existing: Task,
    updated: Task,
    completedOn: LocalDate,
    completedBy: String? = null,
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
    } else if (!existing.isCompleted && updated.isCompleted) {
        completionSuccessor(existing, completedOn)?.let { next ->
            successor = insertTask(next.copy(manualOrder = nextManualOrder(next.date)))
            check(successor.id > 0)
        }
    }
    val saved = updated.copy(
        sharedCompletion = when {
            !updated.isCompleted || updated.sharedListId == null -> null
            existing.isCompleted -> existing.sharedCompletion
            else -> SharedCompletion.of(System.currentTimeMillis(), completedBy)
        },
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

/** Tamamlanınca tekrarlayan işin sıradaki kaydı; tekrar bitmişse null. Sırayı çağıran belirler. */
internal fun completionSuccessor(existing: Task, completedOn: LocalDate): Task? {
    if (!existing.isRepeating || existing.repeatType != RepeatType.AFTER_COMPLETION || existing.date == null ||
        existing.isInTrash || existing.isArchived || existing.isSkipped
    ) return null
    val options = existing.repeatOptions
    val nextDate = completedOn.plusDays(existing.repeatInterval.coerceAtLeast(1).toLong())
    val remaining = options.totalOccurrences?.minus(1)
    if (remaining == 0 || options.endDate != null && nextDate > options.endDate) return null
    return existing.copy(
        id = 0,
        isCompleted = false,
        icsEventKey = null,
        decisionNote = null,
        decisionSourceId = null,
        workPartSourceId = null,
        mutedPlanningSuggestion = null,
        date = nextDate,
        deadlineDate = null,
        createdAt = System.currentTimeMillis(),
        loggedMinutes = 0,
        sharedCompletion = null,
        sharedRowReceivedAt = null,
        rescheduleCount = 0,
        repeatOptions = options.withoutTemplateSchedule().copy(
            totalOccurrences = remaining,
            completionSuccessorId = null,
        ),
        seriesId = null,
        subtasks = existing.subtasks.map {
            it.copy(id = UUID.randomUUID().toString(), isCompleted = false)
        },
    )
}
