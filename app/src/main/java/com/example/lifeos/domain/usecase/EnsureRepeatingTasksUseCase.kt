package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.RepeatOccurrenceCalculator
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

/**
 * Materializes missing repeating-task occurrences for a date or range.
 * Lives in the domain layer per Google's app architecture guidance.
 */
class EnsureRepeatingTasksUseCase @Inject constructor(
    private val repository: TaskRepository,
) {

    suspend operator fun invoke(targetDate: LocalDate): List<Task> = repository.withTaskTransaction {
        val anchors = repository.getRepeatingSeriesAnchors()
        val created = ArrayList<Task>()
        for (anchor in anchors) {
            if (anchor.isArchived) continue
            if ((anchor.kind == LifeItemKind.HABIT) || (anchor.kind == LifeItemKind.NOTE)) continue
            if (!RepeatOccurrenceCalculator.occursOn(anchor, targetDate)) continue
            val seriesId = anchor.seriesId ?: anchor.id
            if (!repository.hasOccurrence(seriesId, targetDate)) {
                created += repository.insertTask(occurrenceFrom(anchor, targetDate, seriesId))
            }
        }
        created
    }

    suspend fun materializeUpcoming(anchor: Task, until: LocalDate): List<Task> =
        repository.withTaskTransaction {
            val current = repository.getTaskById(anchor.id)
            if (current == null || !current.isRepeating || current.seriesId != current.id ||
                current.isArchived || current.isInTrash
            ) return@withTaskTransaction emptyList()
            val seriesId = current.id
            val dates = RepeatOccurrenceCalculator.upcomingThrough(current, until)

            val created = ArrayList<Task>()
            for (date in dates) {
                if (!repository.hasOccurrence(seriesId, date)) {
                    created += repository.insertTask(occurrenceFrom(current, date, seriesId))
                }
            }
            created
        }

    private fun occurrenceFrom(anchor: Task, date: LocalDate, seriesId: Long): Task {
        return anchor.copy(
            id = 0,
            icsEventKey = null,
            decisionNote = null,
            decisionSourceId = null,
            workPartSourceId = null,
            mutedPlanningSuggestion = null,
            date = date,
            deadlineDate = null,
            isCompleted = false,
            isSkipped = false,
            repeatOptions = anchor.repeatOptions.withoutTemplateSchedule(),
            createdAt = System.currentTimeMillis(),
            seriesId = seriesId,
            subtasks = anchor.subtasks.map { subtask ->
                subtask.copy(
                    id = java.util.UUID.randomUUID().toString(),
                    isCompleted = false,
                )
            },
        )
    }
}
