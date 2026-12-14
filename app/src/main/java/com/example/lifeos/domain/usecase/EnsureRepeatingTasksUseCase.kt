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

    suspend operator fun invoke(targetDate: LocalDate): List<Task> {
        val anchors = repository.getRepeatingSeriesAnchors()
        val created = ArrayList<Task>()
        for (anchor in anchors) {
            if (anchor.isArchived) continue
            if ((anchor.kind == LifeItemKind.HABIT) || (anchor.kind == LifeItemKind.NOTE)) continue
            val anchorDate = anchor.date ?: continue
            if (!RepeatOccurrenceCalculator.occursOn(
                    anchorDate = anchorDate,
                    repeatType = anchor.repeatType,
                    repeatInterval = anchor.repeatInterval,
                    targetDate = targetDate,
                )
            ) {
                continue
            }
            val seriesId = anchor.seriesId ?: anchor.id
            if (!repository.hasOccurrence(seriesId, targetDate)) {
                created += repository.insertTask(occurrenceFrom(anchor, targetDate, seriesId))
            }
        }
        return created
    }

    suspend fun materializeUpcoming(anchor: Task, until: LocalDate): List<Task> {
        val anchorDate = anchor.date ?: return emptyList()
        val seriesId = anchor.seriesId ?: anchor.id
        val dates = RepeatOccurrenceCalculator.occurrencesBetween(
            anchorDate = anchorDate,
            repeatType = anchor.repeatType,
            repeatInterval = anchor.repeatInterval,
            startExclusive = anchorDate,
            endInclusive = until,
        )

        val created = ArrayList<Task>()
        for (date in dates) {
            if (!repository.hasOccurrence(seriesId, date)) {
                created += repository.insertTask(occurrenceFrom(anchor, date, seriesId))
            }
        }
        return created
    }

    private fun occurrenceFrom(anchor: Task, date: LocalDate, seriesId: Long): Task {
        return anchor.copy(
            id = 0,
            date = date,
            isCompleted = false,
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
