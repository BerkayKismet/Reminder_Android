package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.ProjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ArchiveProjectUseCaseTest {

    @Test
    fun archivesProjectAndClearsTaskAndGoalLinks() = runBlocking {
        val projects = FakeProjectRepository()
        val tasks = FakeTaskRepository()
        val goals = FakeGoalRepository()
        val projectId = projects.insertProject(
            Project(title = "Taşınma", categoryId = 1L, createdAt = 1L),
        )
        val linkedTask = tasks.insertTask(
            Task(
                title = "Kutu",
                date = LocalDate.of(2026, 3, 10),
                categoryId = 1L,
                kind = LifeItemKind.TASK,
                projectId = projectId,
            ),
        )
        goals.insertGoal(
            Goal(title = "Hedef", categoryId = 1L, projectId = projectId),
        )
        val useCase = ArchiveProjectUseCase(projects, tasks, goals)

        useCase(projectId)

        assertTrue(projects.getProjectById(projectId)!!.isArchived)
        assertNull(tasks.getTaskById(linkedTask.id)?.projectId)
        assertNull(goals.getGoalById(1L)?.projectId)
    }

    private class FakeProjectRepository : ProjectRepository {
        private val projects = mutableListOf<Project>()
        private var nextId = 1L

        override fun observeActiveProjects(): Flow<List<Project>> =
            flowOf(projects.filterNot { it.isArchived })

        override fun observeAllProjects(): Flow<List<Project>> = flowOf(projects)
        override suspend fun getAllProjects(): List<Project> = projects.toList()
        override suspend fun getProjectById(id: Long): Project? = projects.find { it.id == id }
        override suspend fun getProjectsByCategoryId(categoryId: Long): List<Project> =
            projects.filter { it.categoryId == categoryId }

        override suspend fun insertProject(project: Project): Long {
            val id = if (project.id == 0L) nextId++ else project.id
            projects.removeAll { it.id == id }
            projects += project.copy(id = id)
            return id
        }

        override suspend fun updateProject(project: Project) {
            projects.removeAll { it.id == project.id }
            projects += project
        }

        override suspend fun archiveProject(id: Long, archived: Boolean) {
            val index = projects.indexOfFirst { it.id == id }
            if (index >= 0) projects[index] = projects[index].copy(isArchived = archived)
        }

        override suspend fun deleteProject(project: Project) {
            projects.removeAll { it.id == project.id }
        }

        override suspend fun replaceAllProjects(projects: List<Project>) {
            this.projects.clear()
            this.projects += projects
        }
    }

    private class FakeGoalRepository : GoalRepository {
        private val goals = mutableListOf<Goal>()
        private var nextId = 1L

        override fun observeActiveGoals(): Flow<List<Goal>> = emptyFlow()
        override fun observeAllGoals(): Flow<List<Goal>> = emptyFlow()
        override suspend fun getAllGoals(): List<Goal> = goals.toList()
        override suspend fun getGoalById(id: Long): Goal? = goals.find { it.id == id }
        override suspend fun getGoalsByCategoryId(categoryId: Long): List<Goal> =
            goals.filter { it.categoryId == categoryId }

        override suspend fun insertGoal(goal: Goal): Long {
            val id = if (goal.id == 0L) nextId++ else goal.id
            goals.removeAll { it.id == id }
            goals += goal.copy(id = id)
            return id
        }

        override suspend fun updateGoal(goal: Goal, expected: Goal?) {
            goals.removeAll { it.id == goal.id }
            goals += goal
        }

        override suspend fun archiveGoal(id: Long, archived: Boolean) {
            val index = goals.indexOfFirst { it.id == id }
            if (index >= 0) goals[index] = goals[index].copy(isArchived = archived)
        }

        override suspend fun deleteGoal(goal: Goal) {
            goals.removeAll { it.id == goal.id }
        }

        override suspend fun replaceAllGoals(goals: List<Goal>) {
            this.goals.clear()
            this.goals += goals
        }

        override suspend fun clearProjectLinks(projectId: Long) {
            goals.replaceAll { goal ->
                if (goal.projectId == projectId) goal.copy(projectId = null) else goal
            }
        }

        override suspend fun clearHabitLinks(habitId: Long) {
            goals.replaceAll { goal ->
                if (goal.linkedHabitId == habitId) goal.copy(linkedHabitId = null) else goal
            }
        }
    }
}
