package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HabitRepository {
    fun observeActiveHabits(): Flow<List<Task>>
    suspend fun getActiveHabits(): List<Task>
    fun observeCompletionsForDate(date: LocalDate): Flow<List<HabitCompletion>>
    suspend fun getCompletionsForDate(date: LocalDate): List<HabitCompletion>
    suspend fun getCompletion(habitId: Long, date: LocalDate): HabitCompletion?
    suspend fun upsertCompletion(completion: HabitCompletion)
    suspend fun deleteCompletion(habitId: Long, date: LocalDate)
    suspend fun updateCompletion(
        habitId: Long,
        date: LocalDate,
        update: (HabitCompletion?) -> HabitCompletion?,
    ): HabitCompletion? {
        val previous = getCompletion(habitId, date)
        val next = update(previous)
        if (next != previous) {
            if (next == null) deleteCompletion(habitId, date) else upsertCompletion(next)
        }
        return next
    }

    suspend fun getAllCompletions(): List<HabitCompletion>
    fun observeAllCompletions(): Flow<List<HabitCompletion>>
    suspend fun replaceAllCompletions(completions: List<HabitCompletion>)
}
