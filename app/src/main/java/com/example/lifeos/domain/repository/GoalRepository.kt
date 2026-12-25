package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.Goal
import kotlinx.coroutines.flow.Flow

interface GoalRepository {
    fun observeActiveGoals(): Flow<List<Goal>>
    suspend fun getAllGoals(): List<Goal>
    suspend fun getGoalById(id: Long): Goal?
    suspend fun insertGoal(goal: Goal): Long
    suspend fun updateGoal(goal: Goal, expected: Goal? = null)
    suspend fun archiveGoal(id: Long, archived: Boolean = true)
    suspend fun replaceAllGoals(goals: List<Goal>)
    suspend fun clearProjectLinks(projectId: Long)
    suspend fun clearHabitLinks(habitId: Long)
}
