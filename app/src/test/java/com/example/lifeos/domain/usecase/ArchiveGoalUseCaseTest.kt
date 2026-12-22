package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveGoalUseCaseTest {

    @Test
    fun archivesGoal() = runBlocking {
        val goals = FakeGoalRepository()
        val id = goals.insertGoal(Goal(title = "Okuma", categoryId = 1L))
        val useCase = ArchiveGoalUseCase(goals)

        useCase(id)

        assertTrue(goals.getGoalById(id)!!.isArchived)
    }

    @Test
    fun unarchivesGoal() = runBlocking {
        val goals = FakeGoalRepository()
        val id = goals.insertGoal(Goal(title = "Okuma", categoryId = 1L, isArchived = true))
        val useCase = ArchiveGoalUseCase(goals)

        useCase(id, archived = false)

        assertFalse(goals.getGoalById(id)!!.isArchived)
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

        override suspend fun clearProjectLinks(projectId: Long) = Unit
        override suspend fun clearHabitLinks(habitId: Long) = Unit
    }
}
