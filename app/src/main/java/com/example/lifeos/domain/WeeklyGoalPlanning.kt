package com.example.lifeos.domain

import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.GoalStatus
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class WeeklyGoalPlan(
    val goal: Goal,
    val project: Project,
    val progress: GoalProgress,
    val neededThisWeek: Int?,
    val plannedTasks: List<Task>,
    val loggedMinutes: Long,
    val slots: List<LocalDateTime>,
)

object WeeklyGoalPlanning {
    const val SESSION_MINUTES = 30

    fun summarize(
        goals: List<Goal>,
        projects: List<Project>,
        tasks: List<Task>,
        completions: List<HabitCompletion>,
        now: LocalDateTime,
        availability: WorkAvailability,
    ): List<WeeklyGoalPlan> {
        val today = now.toLocalDate()
        val week = TimeBlockPlanner.weekDates(today)
        val activeProjects = projects.filter { !it.isArchived && it.status == ProjectStatus.ACTIVE }
            .associateBy(Project::id)
        val visibleTasks = tasks.filterNot { it.isArchived || it.isInTrash || it.isSkipped }
        val splitSources = TaskPlanningRules.workPartSourceIds(visibleTasks)
        val slots by lazy { week.filter { it >= today }.flatMap { slotsOn(tasks, it, now, availability) } }
        return goals.mapNotNull { goal ->
            val project = activeProjects[goal.projectId] ?: return@mapNotNull null
            val end = endOfGoal(goal)
            if (goal.isArchived || goal.status != GoalStatus.ACTIVE ||
                goal.startDate > week.last() || (end != null && end < today)
            ) return@mapNotNull null

            val progress = GoalProgressCalculator.progress(goal, completions, visibleTasks, today)
            val projectTasks = visibleTasks.filter { it.projectId == project.id && it.kind == LifeItemKind.TASK }
            val planned = projectTasks.filter { task ->
                task.id !in splitSources && planDate(task) in week
            }.sortedWith(compareBy(::planDate).thenBy { TimeBlockPlanner.timedBlockStart(it) }.thenBy(Task::id))
            val from = maxOf(today, goal.startDate)
            val through = minOf(week.last(), end ?: week.last())
            if (from > through) return@mapNotNull null
            val needed = if (goal.metricTarget > 0 && end != null) {
                val remaining = (progress.denominator - progress.numerator).coerceAtLeast(0)
                val remainingDays = ChronoUnit.DAYS.between(from, end) + 1
                val daysThisWeek = ChronoUnit.DAYS.between(from, through) + 1
                ((remaining * daysThisWeek + remainingDays - 1) / remainingDays).toInt()
            } else null

            WeeklyGoalPlan(
                goal = goal,
                project = project,
                progress = progress,
                neededThisWeek = needed,
                plannedTasks = planned,
                loggedMinutes = projectTasks.filter { planDate(it) in week }.sumOf { it.loggedMinutes.toLong() },
                slots = if (progress.isAchieved && goal.metricTarget > 0) emptyList()
                    else slots.filter { it.toLocalDate() in from..through },
            )
        }
    }

    fun canSchedule(
        plan: WeeklyGoalPlan,
        start: LocalDateTime,
        tasks: List<Task>,
        now: LocalDateTime,
        availability: WorkAvailability,
    ): Boolean {
        val date = start.toLocalDate()
        val through = minOf(TimeBlockPlanner.weekDates(now.toLocalDate()).last(), endOfGoal(plan.goal) ?: LocalDate.MAX)
        if (start <= now || date !in plan.goal.startDate..through || start.second != 0 || start.nano != 0 ||
            (plan.goal.metricTarget > 0 && plan.progress.isAchieved) ||
            ZoneId.systemDefault().rules.getValidOffsets(start).size != 1
        ) return false
        return gapsOn(tasks, date, availability).any {
            start >= it.start && start.plusMinutes(SESSION_MINUTES.toLong()) <= it.end
        }
    }

    private fun planDate(task: Task): LocalDate? =
        TimeBlockPlanner.timedBlockStart(task)?.toLocalDate() ?: task.date

    private fun endOfGoal(goal: Goal): LocalDate? = goal.endDate ?: when (goal.period) {
        GoalPeriod.WEEKLY -> goal.startDate.plusWeeks(1).minusDays(1)
        GoalPeriod.MONTHLY -> goal.startDate.plusMonths(1).minusDays(1)
        GoalPeriod.QUARTERLY -> goal.startDate.plusMonths(3).minusDays(1)
        GoalPeriod.YEARLY -> goal.startDate.plusYears(1).minusDays(1)
        GoalPeriod.CUSTOM -> null
    }

    private fun slotsOn(
        tasks: List<Task>,
        day: LocalDate,
        now: LocalDateTime,
        availability: WorkAvailability,
    ): List<LocalDateTime> {
        val earliest = now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
        val zone = ZoneId.systemDefault()
        return gapsOn(tasks, day, availability).flatMap { gap ->
            val first = maxOf(gap.start, earliest)
            val minute = first.truncatedTo(ChronoUnit.MINUTES)
            val start = if (first == minute) minute else minute.plusMinutes(1)
            generateSequence(start) { it.plusMinutes(SESSION_MINUTES.toLong()) }
                .takeWhile { it.plusMinutes(SESSION_MINUTES.toLong()) <= gap.end }
                .filter { zone.rules.getValidOffsets(it).size == 1 }
                .toList()
        }
    }

    private fun gapsOn(tasks: List<Task>, day: LocalDate, availability: WorkAvailability): List<PlanInterval> {
        val windows = if (availability.windowsOn(day) == null) {
            WorkAvailability(mapOf(WorkDay.Exception(day) to listOf(WorkWindow(9 * 60, 21 * 60))))
        } else availability
        return PlanAvailabilityFinder.forDay(tasks, day, SESSION_MINUTES, 0, 0, windows).availableIntervals
    }
}
