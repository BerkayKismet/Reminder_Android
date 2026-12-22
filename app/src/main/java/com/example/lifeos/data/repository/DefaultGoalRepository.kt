package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.dao.GoalDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultGoalRepository @Inject constructor(
    private val goalDao: GoalDao,
    private val database: TaskDatabase,
) : GoalRepository {

    override fun observeActiveGoals(): Flow<List<Goal>> =
        goalDao.observeActiveGoals().map { entities -> entities.map { it.toDomain() } }

    override fun observeAllGoals(): Flow<List<Goal>> =
        goalDao.observeAllGoals().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllGoals(): List<Goal> =
        goalDao.getAllGoals().map { it.toDomain() }

    override suspend fun getGoalById(id: Long): Goal? =
        goalDao.getGoalById(id)?.toDomain()

    override suspend fun getGoalsByCategoryId(categoryId: Long): List<Goal> =
        goalDao.getGoalsByCategoryId(categoryId).map { it.toDomain() }

    override suspend fun insertGoal(goal: Goal): Long =
        goalDao.insertGoal(goal.toEntity())

    override suspend fun updateGoal(goal: Goal, expected: Goal?) {
        if (expected == null) {
            goalDao.updateGoal(goal.toEntity())
        } else {
            database.withTransaction {
                check(goalDao.getGoalById(goal.id)?.toDomain() == expected)
                goalDao.updateGoal(goal.toEntity())
            }
        }
    }

    override suspend fun archiveGoal(id: Long, archived: Boolean) =
        goalDao.updateArchived(id, archived)

    override suspend fun deleteGoal(goal: Goal) =
        goalDao.deleteGoal(goal.toEntity())

    override suspend fun replaceAllGoals(goals: List<Goal>) {
        goalDao.deleteAllGoals()
        if (goals.isNotEmpty()) {
            goalDao.insertGoals(goals.map { it.toEntity() })
        }
    }

    override suspend fun clearProjectLinks(projectId: Long) =
        goalDao.clearProjectLinks(projectId)

    override suspend fun clearHabitLinks(habitId: Long) =
        goalDao.clearHabitLinks(habitId)
}
