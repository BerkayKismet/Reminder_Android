package com.example.lifeos.domain

import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalStatus
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isHabitPausedOn
import java.time.LocalDate

data class GoalProgress(
    val goalId: Long,
    /** 0f..1f */
    val ratio: Float,
    val numerator: Int,
    val denominator: Int,
    val isAchieved: Boolean,
)

/**
 * Hedef ilerlemesi: habit log → proje görevleri → manuel metrik sırası.
 */
object GoalProgressCalculator {
    fun progress(
        goal: Goal,
        habitCompletions: List<HabitCompletion> = emptyList(),
        projectTasks: List<Task> = emptyList(),
        today: LocalDate = LocalDate.now(),
    ): GoalProgress {
        if (goal.status == GoalStatus.ACHIEVED && goal.metricTarget <= 0) {
            return GoalProgress(
                goalId = goal.id,
                ratio = 1f,
                numerator = 1,
                denominator = 1,
                isAchieved = true,
            )
        }

        val recorded = GoalHistory.points(goal, today).lastOrNull()?.total ?: 0L
        fun withHistory(base: Int, target: Int): GoalProgress {
            val total = (base + recorded).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val progress = ratioProgress(goal.id, total, target)
            val actual = progress.copy(numerator = total)
            return if (goal.status == GoalStatus.ACHIEVED) {
                actual.copy(ratio = 1f, isAchieved = true)
            } else {
                actual
            }
        }

        val habitId = goal.linkedHabitId
        if (habitId != null && habitId > 0L) {
            val habit = projectTasks.firstOrNull { it.id == habitId }
            val inWindow = habitCompletions.filter {
                it.habitId == habitId && habit?.isHabitPausedOn(it.date) != true &&
                    !it.date.isBefore(goal.startDate) &&
                    (goal.endDate == null || !it.date.isAfter(goal.endDate))
            }
            val done = inWindow.sumOf { it.count.coerceAtLeast(1).toLong() }
                .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val target = goal.metricTarget.takeIf { it > 0 } ?: defaultHabitTarget(goal, today)
            return if (goal.metricTarget > 0) withHistory(done, target) else ratioProgress(goal.id, done, target)
        }

        val projectId = goal.projectId
        if (projectId != null && projectId > 0L) {
            val linked = projectTasks.filter {
                !it.isArchived &&
                    it.projectId == projectId &&
                    it.workPartSourceId == null &&
                    it.kind != LifeItemKind.NOTE &&
                    it.kind != LifeItemKind.HABIT
            }
            val total = linked.size
            val done = linked.count { it.isCompleted }
            if (total == 0 && goal.metricTarget <= 0) {
                return GoalProgress(
                    goalId = goal.id,
                    ratio = 0f,
                    numerator = 0,
                    denominator = 0,
                    isAchieved = false,
                )
            }
            val denominator = if (goal.metricTarget > 0) goal.metricTarget else total
            return if (goal.metricTarget > 0) withHistory(done, denominator) else ratioProgress(goal.id, done, denominator)
        }

        val target = goal.metricTarget.coerceAtLeast(0)
        if (target <= 0) {
            return GoalProgress(
                goalId = goal.id,
                ratio = 0f,
                numerator = 0,
                denominator = 0,
                isAchieved = false,
            )
        }
        return withHistory(goal.currentValue.coerceAtLeast(0), target)
    }

    fun openProjectsForArea(
        categoryId: Long,
        projects: List<com.example.lifeos.domain.model.Project>,
    ): Int = projects.count {
        !it.isArchived &&
            it.categoryId == categoryId &&
            it.status != ProjectStatus.DONE
    }

    fun weeklyLoadMinutes(
        categoryId: Long,
        tasks: List<Task>,
        anchor: LocalDate = LocalDate.now(),
    ): Int {
        val splitSourceIds = TaskPlanningRules.workPartSourceIds(tasks)
        val density = WeeklyDensityCalculator.forWeek(
            tasks = tasks.filter { it.categoryId == categoryId && it.id !in splitSourceIds },
            anchor = anchor,
        )
        return density.days.sumOf { it.estimatedMinutes }
    }

    private fun defaultHabitTarget(goal: Goal, today: LocalDate): Int {
        val end = goal.endDate ?: today
        val start = goal.startDate
        val days = (java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1)
            .coerceAtLeast(1)
            .toInt()
        return when (goal.period) {
            com.example.lifeos.domain.model.GoalPeriod.WEEKLY -> 7
            com.example.lifeos.domain.model.GoalPeriod.MONTHLY -> 20
            com.example.lifeos.domain.model.GoalPeriod.QUARTERLY -> 60
            com.example.lifeos.domain.model.GoalPeriod.YEARLY -> 200
            com.example.lifeos.domain.model.GoalPeriod.CUSTOM -> days.coerceAtMost(365)
        }
    }

    private fun ratioProgress(goalId: Long, numerator: Int, denominator: Int): GoalProgress {
        if (denominator <= 0) {
            return GoalProgress(
                goalId = goalId,
                ratio = 0f,
                numerator = numerator.coerceAtLeast(0),
                denominator = 0,
                isAchieved = false,
            )
        }
        val n = numerator.coerceAtLeast(0)
        val ratio = (n.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)
        return GoalProgress(
            goalId = goalId,
            ratio = ratio,
            numerator = n.coerceAtMost(denominator),
            denominator = denominator,
            isAchieved = n >= denominator,
        )
    }
}
