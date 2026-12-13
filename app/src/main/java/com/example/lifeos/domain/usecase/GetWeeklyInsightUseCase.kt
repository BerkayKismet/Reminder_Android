package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.WeeklyInsight
import com.example.lifeos.domain.WeeklyInsightCalculator
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

class GetWeeklyInsightUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val getTaskStatsUseCase: GetTaskStatsUseCase,
) {
    suspend operator fun invoke(today: LocalDate = LocalDate.now()): WeeklyInsight {
        val weekStart = today.minusDays(6)
        val all = taskRepository.getAllTasks()
        val weekTasks = all.filter {
            !it.isArchived &&
                !it.date.isBefore(weekStart) &&
                !it.date.isAfter(today)
        }
        val overdueTasks = all.filter {
            !it.isCompleted && !it.isArchived && it.date.isBefore(today)
        }
        val stats = getTaskStatsUseCase(today)
        return WeeklyInsightCalculator.summarize(
            weekTasks = weekTasks,
            overdueTasks = overdueTasks,
            habitStreakDays = stats.streakDays,
            today = today,
        )
    }
}
