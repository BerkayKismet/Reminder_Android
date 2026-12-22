package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.dao.HabitCompletionDao
import com.example.lifeos.data.local.dao.TaskDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultHabitRepository @Inject constructor(
    private val database: TaskDatabase,
    private val taskDao: TaskDao,
    private val habitCompletionDao: HabitCompletionDao,
) : HabitRepository {

    override fun observeActiveHabits(): Flow<List<Task>> =
        taskDao.observeActiveHabits().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getActiveHabits(): List<Task> =
        taskDao.getActiveHabits().map { it.toDomain() }

    override fun observeCompletionsForDate(date: LocalDate): Flow<List<HabitCompletion>> =
        habitCompletionDao.observeCompletionsForDate(date).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getCompletionsForDate(date: LocalDate): List<HabitCompletion> =
        habitCompletionDao.getCompletionsForDate(date).map { it.toDomain() }

    override suspend fun getCompletion(habitId: Long, date: LocalDate): HabitCompletion? =
        habitCompletionDao.getCompletion(habitId, date)?.toDomain()

    override suspend fun upsertCompletion(completion: HabitCompletion) {
        habitCompletionDao.upsert(completion.toEntity())
    }

    override suspend fun deleteCompletion(habitId: Long, date: LocalDate) {
        habitCompletionDao.deleteCompletion(habitId, date)
    }

    override suspend fun updateCompletion(
        habitId: Long,
        date: LocalDate,
        update: (HabitCompletion?) -> HabitCompletion?,
    ): HabitCompletion? = database.withTransaction {
        super.updateCompletion(habitId, date, update)
    }

    override suspend fun getAllCompletions(): List<HabitCompletion> =
        habitCompletionDao.getAll().map { it.toDomain() }

    override fun observeAllCompletions(): Flow<List<HabitCompletion>> =
        habitCompletionDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun replaceAllCompletions(completions: List<HabitCompletion>) {
        habitCompletionDao.deleteAll()
        if (completions.isNotEmpty()) {
            habitCompletionDao.insertAll(completions.map { it.toEntity() })
        }
    }
}
