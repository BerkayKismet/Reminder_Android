package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

/**
 * Inbox notunu göreve çevirir (aynı satır, kind değişir).
 */
class PromoteNoteToTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(
        noteId: Long,
        date: LocalDate = LocalDate.now(),
    ): Task? {
        val note = taskRepository.getTaskById(noteId) ?: return null
        if (note.kind != LifeItemKind.NOTE || note.isArchived || note.decisionNote != null) return null

        val promoted = note.copy(
            kind = LifeItemKind.TASK,
            date = date,
            isCompleted = false,
            isRepeating = false,
            repeatInterval = 0,
            repeatType = RepeatType.NONE,
            seriesId = null,
            hasNotification = false,
            manualOrder = taskRepository.nextManualOrder(date),
        )
        taskRepository.updateTask(promoted)
        return promoted
    }
}
