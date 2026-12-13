package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.TaskStatsCalculator
import com.example.lifeos.domain.model.TaskStats
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

class GetTaskStatsUseCase @Inject constructor(
    private val taskRepository: TaskRepository
) {
    suspend operator fun invoke(today: LocalDate = LocalDate.now()): TaskStats {
        val weekStart = today.minusDays(6)
        val completedDates = taskRepository.getCompletedDates(today).toSet()
        val streak = TaskStatsCalculator.calculateStreak(completedDates, today)
        return TaskStats(
            completedToday = taskRepository.countCompletedOn(today),
            totalToday = taskRepository.countTasksOn(today),
            completedThisWeek = taskRepository.countCompletedBetween(weekStart, today),
            totalThisWeek = taskRepository.countTasksBetween(weekStart, today),
            streakDays = streak.days,
            streakForgivenMisses = streak.forgivenMisses,
        )
    }
}
