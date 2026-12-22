package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.util.UUID

/**
 * T5 kayıt kopyalama: içerik ve alt görevler yeni tarihe taşınır;
 * tamamlanma, eski seri ve erteleme geçmişi taşınmaz.
 */
object TaskCopyRules {
    fun canCopy(task: Task): Boolean =
        !task.isInTrash &&
            !task.isArchived &&
            when (task.kind) {
                LifeItemKind.TASK,
                LifeItemKind.EVENT,
                LifeItemKind.REMINDER,
                -> true
                LifeItemKind.HABIT,
                LifeItemKind.NOTE,
                -> false
            }

    /**
     * Kaynağın bağımsız kopyası. Tekrarlayan kayıt tek seferlik olur;
     * alt görevler yeni kimlikle ve tamamlanmamış gelir.
     */
    fun draftForNewDate(
        source: Task,
        targetDate: LocalDate,
        manualOrder: Int,
        nowEpochMillis: Long = System.currentTimeMillis(),
        newSubtaskId: () -> String = { UUID.randomUUID().toString() },
    ): Task {
        require(canCopy(source)) { "Task cannot be copied" }
        return source.copy(
            id = 0,
            icsEventKey = null,
            decisionNote = null,
            decisionSourceId = null,
            workPartSourceId = null,
            mutedPlanningSuggestion = null,
            date = targetDate,
            isCompleted = false,
            isRepeating = false,
            repeatOptions = RepeatOptions(),
            repeatInterval = 0,
            repeatType = RepeatType.NONE,
            createdAt = nowEpochMillis,
            seriesId = null,
            rescheduleCount = 0,
            loggedMinutes = 0,
            isSkipped = false,
            isArchived = false,
            deletedAt = null,
            manualOrder = manualOrder,
            subtasks = source.subtasks.map { subtask ->
                subtask.copy(
                    id = newSubtaskId(),
                    isCompleted = false,
                )
            },
        )
    }
}
