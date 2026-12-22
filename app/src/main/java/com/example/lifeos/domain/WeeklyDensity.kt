package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DayDensity(
    val date: LocalDate,
    val taskCount: Int,
    val estimatedMinutes: Int,
) {
    val intensity: Float
        get() = when {
            estimatedMinutes <= 0 && taskCount <= 0 -> 0f
            estimatedMinutes >= 240 || taskCount >= 8 -> 1f
            estimatedMinutes > 0 -> (estimatedMinutes / 240f).coerceIn(0.15f, 1f)
            else -> (taskCount / 8f).coerceIn(0.15f, 1f)
        }
}

data class WeeklyDensity(
    val weekStart: LocalDate,
    val days: List<DayDensity>,
)

object WeeklyDensityCalculator {
    fun forWeek(
        tasks: List<Task>,
        anchor: LocalDate = LocalDate.now(),
    ): WeeklyDensity {
        val weekStart = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val splitSourceIds = TaskPlanningRules.workPartSourceIds(tasks)
        val days = (0..6).map { offset ->
            val date = weekStart.plusDays(offset.toLong())
            val dayTasks = tasks.filter {
                !it.isArchived &&
                    !it.isCompleted && !it.isSkipped && !it.isInTrash &&
                    it.id !in splitSourceIds &&
                    it.date == date &&
                    it.kind != LifeItemKind.NOTE
            }
            DayDensity(
                date = date,
                taskCount = dayTasks.size,
                estimatedMinutes = dayTasks.mapNotNull { it.estimatedMinutes?.takeIf { m -> m > 0 } }.sum(),
            )
        }
        return WeeklyDensity(weekStart = weekStart, days = days)
    }
}
