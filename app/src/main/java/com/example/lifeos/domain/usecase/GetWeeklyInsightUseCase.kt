package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.TaskStatsCalculator
import com.example.lifeos.domain.WeeklyInsight
import com.example.lifeos.domain.WeeklyInsightCalculator
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

class GetWeeklyInsightUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(today: LocalDate = LocalDate.now()): WeeklyInsight {
        val weekStart = today.minusDays(6)
        val all = taskRepository.getAllTasks()
        val weekTasks = all.filter { task ->
            val date = task.date ?: return@filter false
            !task.isArchived &&
                !date.isBefore(weekStart) &&
                !date.isAfter(today)
        }
        val overdueTasks = all.filter { task ->
            val date = task.date ?: return@filter false
            !task.isCompleted && !task.isArchived && date.isBefore(today)
        }
        val completedDates = taskRepository.getCompletedDates(today).toSet()
        return WeeklyInsightCalculator.summarize(
            weekTasks = weekTasks,
            overdueTasks = overdueTasks,
            habitStreakDays = TaskStatsCalculator.streakDays(completedDates, today),
            today = today,
        )
    }
}
