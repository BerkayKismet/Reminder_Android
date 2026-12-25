package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.WeeklyGoalPlan
import com.example.lifeos.domain.WeeklyGoalPlanning
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDateTime
import javax.inject.Inject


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
    ): List<WeeklyGoalPlan> = WeeklyGoalPlanning.summarize(
        goals.getAllGoals(), projectList, taskList, habits.getAllCompletions(), now,
    )
}
