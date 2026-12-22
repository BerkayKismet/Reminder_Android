package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

data class DailyCapacity(
    val availableMinutes: Int,
    val plannedMinutes: Long,
    val unknownDurationCount: Int,
) {
    val overflowMinutes: Long get() = (plannedMinutes - availableMinutes).coerceAtLeast(0)
}

object DailyCapacityCalculator {
    const val DEFAULT_AVAILABLE_MINUTES = 480
    const val MAX_AVAILABLE_MINUTES = 24 * 60

    fun forDay(tasks: List<Task>, date: LocalDate, availableMinutes: Int): DailyCapacity {
        require(availableMinutes in 0..MAX_AVAILABLE_MINUTES)
        var plannedMinutes = 0L
        var unknownDurationCount = 0
        val splitSourceIds = TaskPlanningRules.workPartSourceIds(tasks)
        for (task in tasks) {
            if (task.kind != LifeItemKind.TASK || task.date != date || task.isCompleted ||
                task.isArchived || task.isSkipped || task.isInTrash || task.id in splitSourceIds
            ) continue

            val minutes = task.estimatedMinutes
            if (minutes != null && minutes > 0) {
                plannedMinutes += minutes
            } else {
                unknownDurationCount++
            }
        }
        return DailyCapacity(availableMinutes, plannedMinutes, unknownDurationCount)
    }
}
