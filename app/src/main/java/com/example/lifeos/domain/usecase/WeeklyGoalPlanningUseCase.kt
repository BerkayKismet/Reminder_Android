package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.WeeklyGoalPlan
import com.example.lifeos.domain.WeeklyGoalPlanning
import com.example.lifeos.domain.WorkAvailability
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDateTime
import javax.inject.Inject

data class GoalSessionResult(val plans: List<WeeklyGoalPlan>, val saved: Boolean)

class WeeklyGoalPlanningUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val habits: HabitRepository,
    private val projects: ProjectRepository,
    private val tasks: TaskRepository,
) {
    suspend operator fun invoke(
        projectList: List<Project>,
        taskList: List<Task>,
        now: LocalDateTime,
        availability: WorkAvailability,
    ): List<WeeklyGoalPlan> = WeeklyGoalPlanning.summarize(
        goals.getAllGoals(), projectList, taskList, habits.getAllCompletions(), now, availability,
    )

    suspend fun schedule(
        goalId: Long,
        start: LocalDateTime,
        availability: WorkAvailability,
        now: LocalDateTime = LocalDateTime.now(),
    ): GoalSessionResult = tasks.withTaskTransaction {
        val currentProjects = projects.getAllProjects()
        val currentTasks = tasks.getAllTasks()
        val currentGoals = goals.getAllGoals()
        val completions = habits.getAllCompletions()
        val plans = WeeklyGoalPlanning.summarize(currentGoals, currentProjects, currentTasks, completions, now, availability)
        val plan = plans.firstOrNull { it.goal.id == goalId }
        if (plan == null || !WeeklyGoalPlanning.canSchedule(plan, start, currentTasks, now, availability)) {
            return@withTaskTransaction GoalSessionResult(plans, saved = false)
        }

        val date = start.toLocalDate()
        val task = tasks.insertTask(
            Task(
                title = plan.goal.title,
                date = date,
                planTime = start.toLocalTime(),
                categoryId = plan.project.categoryId,
                projectId = plan.project.id,
                estimatedMinutes = WeeklyGoalPlanning.SESSION_MINUTES,
                gtdStatus = GtdStatus.NEXT,
                hasNotification = false,
                manualOrder = tasks.nextManualOrder(date),
            ),
        )
        GoalSessionResult(
            WeeklyGoalPlanning.summarize(currentGoals, currentProjects, currentTasks + task, completions, now, availability),
            saved = true,
        )
    }
}
