package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalProgressEntry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.ProjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UpsertGoalUseCaseTest {

    @Test
    fun insert_linksHabitAndProject() = runBlocking {
        val goals = FakeGoalRepository()
        val projects = FakeProjectRepository(
            listOf(Project(id = 7, title = "Proje", categoryId = 3)),
        )
        val tasks = FakeTaskRepository().apply {
            this.tasks += Task(
                id = 5,
                title = "Su",
                date = LocalDate.now(),
                categoryId = 3,
                kind = LifeItemKind.HABIT,
            )
        }
        val useCase = UpsertGoalUseCase(goals, projects, tasks)
        val saved = useCase(
            UpsertGoalParams(
                title = "Sağlık",
                categoryId = 3,
                projectId = 7,
                linkedHabitId = 5,
                metricTarget = 20,
            ),
        )
        assertTrue(saved.id > 0L)
        assertEquals(7L, saved.projectId)
        assertEquals(5L, saved.linkedHabitId)
        assertEquals(1, goals.goals.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun insert_rejectsBlankTitle() = runBlocking {
        val useCase = UpsertGoalUseCase(
            FakeGoalRepository(),
            FakeProjectRepository(),
            FakeTaskRepository(),
        )
        useCase(UpsertGoalParams(title = "  ", categoryId = 1))
        Unit
    }

    @Test
    fun update_rejectsDuplicateDatesAndAllowsCorrectedRetry() = runBlocking {
        val goals = FakeGoalRepository()
        val useCase = UpsertGoalUseCase(goals, FakeProjectRepository(), FakeTaskRepository())
        val date = LocalDate.of(2026, 3, 2)
        val entry = GoalProgressEntry(date, 2)
        val params = UpsertGoalParams(
            title = "Okuma",
            categoryId = 1,
            metricTarget = 10,
            startDate = date,
            progressHistory = listOf(entry),
        )
        val initial = useCase(params)
        val correction = entry.copy(amount = 4)
        val update = params.copy(existingId = initial.id, expected = initial)

        val failure = runCatching {
            useCase(update.copy(progressHistory = listOf(entry, correction)))
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
        assertEquals(initial, goals.getGoalById(initial.id))

        val saved = useCase(update.copy(progressHistory = listOf(correction)))
        assertEquals(listOf(correction), goals.getGoalById(initial.id)?.progressHistory)
        assertEquals(saved, goals.getGoalById(initial.id))
    }

    private class FakeGoalRepository : GoalRepository {
        val goals = mutableListOf<Goal>()
        private var nextId = 1L

        override fun observeActiveGoals(): Flow<List<Goal>> =
            flowOf(goals.filterNot { it.isArchived })

        override fun observeAllGoals(): Flow<List<Goal>> = flowOf(goals)
        override suspend fun getAllGoals(): List<Goal> = goals.toList()
        override suspend fun getGoalById(id: Long): Goal? = goals.find { it.id == id }
        override suspend fun getGoalsByCategoryId(categoryId: Long): List<Goal> =
            goals.filter { it.categoryId == categoryId && !it.isArchived }

        override suspend fun insertGoal(goal: Goal): Long {
            val id = nextId++
            goals += goal.copy(id = id)
            return id
        }

        override suspend fun updateGoal(goal: Goal, expected: Goal?) {
            val index = goals.indexOfFirst { it.id == goal.id }
            if (expected != null) check(goals.getOrNull(index) == expected)
            if (index >= 0) goals[index] = goal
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
            this.goals.addAll(goals)
        }

        override suspend fun clearProjectLinks(projectId: Long) {
            goals.replaceAll {
                if (it.projectId == projectId) it.copy(projectId = null) else it
            }
        }

        override suspend fun clearHabitLinks(habitId: Long) {
            goals.replaceAll {
                if (it.linkedHabitId == habitId) it.copy(linkedHabitId = null) else it
            }
        }
    }

    private class FakeProjectRepository(
        seed: List<Project> = emptyList(),
    ) : ProjectRepository {
        private val projects = seed.toMutableList()

        override fun observeActiveProjects(): Flow<List<Project>> =
            flowOf(projects.filterNot { it.isArchived })

        override fun observeAllProjects(): Flow<List<Project>> = flowOf(projects)
        override suspend fun getAllProjects(): List<Project> = projects.toList()
        override suspend fun getProjectById(id: Long): Project? = projects.find { it.id == id }
        override suspend fun getProjectsByCategoryId(categoryId: Long): List<Project> =
            projects.filter { it.categoryId == categoryId }

        override suspend fun insertProject(project: Project): Long = project.id
        override suspend fun updateProject(project: Project) = Unit
        override suspend fun archiveProject(id: Long, archived: Boolean) = Unit
        override suspend fun deleteProject(project: Project) = Unit
        override suspend fun replaceAllProjects(projects: List<Project>) = Unit
    }
}
