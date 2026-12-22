package com.example.lifeos.domain

import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.GoalStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class GoalHistoryPoint(val date: LocalDate, val total: Long)

sealed interface GoalPace {
    data class Weekly(val units: Long) : GoalPace
    data class Ended(val remaining: Int) : GoalPace
}

object GoalHistory {
    fun deadline(goal: Goal): LocalDate? = goal.endDate ?: when (goal.period) {
        GoalPeriod.WEEKLY -> goal.startDate.plusWeeks(1).minusDays(1)
        GoalPeriod.MONTHLY -> goal.startDate.plusMonths(1).minusDays(1)
        GoalPeriod.QUARTERLY -> goal.startDate.plusMonths(3).minusDays(1)
        GoalPeriod.YEARLY -> goal.startDate.plusYears(1).minusDays(1)
        GoalPeriod.CUSTOM -> null
    }

    fun points(goal: Goal, today: LocalDate): List<GoalHistoryPoint> {
        val lastDay = minOf(today, deadline(goal) ?: today)
        var total = 0L
        return goal.progressHistory.asSequence()
            .filter { it.date in goal.startDate..lastDay }
            .sortedBy { it.date }
            .map {
                total += it.amount
                GoalHistoryPoint(it.date, total)
            }
            .toList()
    }

    fun pace(goal: Goal, progress: GoalProgress, today: LocalDate): GoalPace? {
        if (goal.isArchived || goal.status != GoalStatus.ACTIVE || goal.metricTarget <= 0 ||
            progress.isAchieved || today < goal.startDate
        ) return null
        val end = deadline(goal) ?: return null
        val remaining = (goal.metricTarget - progress.numerator).coerceAtLeast(0)
        if (remaining == 0) return null
        val daysLeft = ChronoUnit.DAYS.between(today, end) + 1
        if (daysLeft <= 0) return GoalPace.Ended(remaining)
        val weekDays = 7L
        val pacingDays = daysLeft.coerceAtLeast(weekDays)
        return GoalPace.Weekly((remaining * weekDays + pacingDays - 1) / pacingDays)
    }
}
