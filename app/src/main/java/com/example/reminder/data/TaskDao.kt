package com.example.reminder.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY date ASC")
    fun getAllTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE date = :date ORDER BY createdAt ASC")
    fun getTasksByDate(date: LocalDate): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE date = :date ORDER BY createdAt ASC")
    suspend fun getTasksByDateSync(date: LocalDate): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): Task?

    @Insert
    suspend fun insertTask(task: Task): Long

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("DELETE FROM tasks WHERE taskItem = :taskItem AND isRepeating = 1 AND repeatType = :repeatType")
    suspend fun deleteAllRepeatingInstances(taskItem: String, repeatType: RepeatType)

    @Query("UPDATE tasks SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean)

    @Query("SELECT * FROM tasks WHERE isRepeating = 1")
    suspend fun getRepeatingTasks(): List<Task>

    @Query("SELECT DISTINCT date FROM tasks WHERE date BETWEEN :startDate AND :endDate")
    suspend fun getTaskDatesInRange(startDate: LocalDate, endDate: LocalDate): List<LocalDate>

    @Query("UPDATE tasks SET hasNotification = :hasNotification, notificationTime = :notificationTime WHERE id = :id")
    suspend fun updateTaskNotification(id: Long, hasNotification: Boolean, notificationTime: LocalTime)
}
