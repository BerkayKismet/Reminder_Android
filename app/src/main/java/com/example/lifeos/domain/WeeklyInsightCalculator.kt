package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

data class WeeklyInsight(
    val completedCount: Int,
    val openCount: Int,
    val overdueCount: Int,
    val habitStreakDays: Int,
    val topRescheduled: List<RescheduleInsight> = emptyList(),
) {
    val hasRescheduleInsight: Boolean
        get() = topRescheduled.isNotEmpty()
}

data class RescheduleInsight(
    val taskId: Long,
    val title: String,
    val rescheduleCount: Int,
)

/**
 * Haftalık özet + yargılamayan erteleme içgörüsü.
 * [Task.rescheduleCount] bildirimi erteleme / tarih kaydırma sayacıdır.
 */
object WeeklyInsightCalculator {
    fun summarize(
        weekTasks: Collection<Task>,
        overdueTasks: Collection<Task>,
        habitStreakDays: Int,
        today: LocalDate = LocalDate.now(),
        topLimit: Int = 3,
    ): WeeklyInsight {
        val timed = weekTasks.filter {
            it.kind != LifeItemKind.NOTE &&
                it.kind != LifeItemKind.REMINDER &&
                it.kind != LifeItemKind.HABIT &&
                !it.isArchived &&
                !it.isSkipped
        }
        val completed = timed.count { task ->
            val date = task.date ?: return@count false
            task.isCompleted && date <= today
        }
        val open = timed.count { !it.isCompleted }
        val overdue = overdueTasks.count {
            !it.isCompleted &&
                !it.isArchived &&
                it.kind != LifeItemKind.HABIT &&
                it.kind != LifeItemKind.NOTE &&
                it.kind != LifeItemKind.REMINDER
        }
        val topRescheduled = timed
            .filter { it.rescheduleCount > 0 && !it.isCompleted }
            .sortedByDescending { it.rescheduleCount }
            .take(topLimit)
            .map {
                RescheduleInsight(
                    taskId = it.id,
                    title = it.title,
                    rescheduleCount = it.rescheduleCount,
                )
            }
        return WeeklyInsight(
            completedCount = completed,
            openCount = open,
            overdueCount = overdue,
            habitStreakDays = habitStreakDays.coerceAtLeast(0),
            topRescheduled = topRescheduled,
        )
    }
}
