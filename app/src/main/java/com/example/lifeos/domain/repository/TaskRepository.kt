package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface TaskRepository {
    suspend fun <T> withTaskTransaction(block: suspend () -> T): T
    fun getTasksByDate(date: LocalDate): Flow<List<Task>>
    suspend fun getTasksByDateSync(date: LocalDate): List<Task>
    fun getUpcomingTasks(from: LocalDate, to: LocalDate): Flow<List<Task>>
    fun getOverdueTasks(before: LocalDate): Flow<List<Task>>
    suspend fun getTaskById(id: Long): Task?
    suspend fun getTasksBySeriesId(seriesId: Long): List<Task>
    suspend fun getSchedulableTasks(from: LocalDate): List<Task>
    suspend fun getAllTasks(): List<Task>
    fun observeActiveTasks(): Flow<List<Task>>
    fun observeTrashedTasks(): Flow<List<Task>>
    suspend fun getTrashedTasks(): List<Task>
    fun observeInboxNotes(): Flow<List<Task>>
    suspend fun getInboxNotes(): List<Task>
    fun observeUndatedInbox(): Flow<List<Task>>
    suspend fun getUndatedInbox(): List<Task>
    fun observeContextReminders(): Flow<List<Task>>
    suspend fun getSchedulableContextReminders(): List<Task>
    suspend fun insertTask(task: Task): Task
    suspend fun restoreTask(task: Task): Task
    suspend fun restoreFromTrash(taskId: Long): Task?
    suspend fun updateTask(task: Task)
    suspend fun deleteTask(task: Task)
    suspend fun deleteTaskCompletely(task: Task): List<Long>
    suspend fun purgeTask(task: Task): List<Long>
    suspend fun discardGeneratedSuccessor(task: Task): Boolean = purgeTask(task).contains(task.id)
    suspend fun purgeExpiredTrash(nowEpochMillis: Long): Int
    suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean)
    suspend fun updateTaskArchived(id: Long, isArchived: Boolean)
    suspend fun reorderTasks(orderedIds: List<Long>)
    suspend fun nextManualOrder(date: LocalDate?): Int
    suspend fun replaceAllTasks(tasks: List<Task>)
    suspend fun getTaskDatesInRange(startDate: LocalDate, endDate: LocalDate): Set<LocalDate>
    suspend fun getEventDatesInRange(startDate: LocalDate, endDate: LocalDate): Set<LocalDate>
    suspend fun getRepeatingSeriesAnchors(): List<Task>
    suspend fun hasOccurrence(seriesId: Long, date: LocalDate): Boolean
    suspend fun assignSeriesId(taskId: Long, seriesId: Long)
    suspend fun countTasksOn(date: LocalDate): Int
    suspend fun countCompletedOn(date: LocalDate): Int
    suspend fun countTasksBetween(from: LocalDate, to: LocalDate): Int
    suspend fun countCompletedBetween(from: LocalDate, to: LocalDate): Int
    suspend fun getCompletedDates(until: LocalDate): List<LocalDate>
    suspend fun getTasksByPersonId(personId: Long): List<Task>
    suspend fun getTasksByAssetId(assetId: Long): List<Task>
    suspend fun getTasksBySharedListId(sharedListId: Long): List<Task>
    suspend fun getTasksByProjectId(projectId: Long): List<Task>
    suspend fun clearPersonLinks(personId: Long)
    suspend fun reassignPersonLinks(fromPersonId: Long, toPersonId: Long)
    suspend fun clearAssetLinks(assetId: Long)
    suspend fun clearSharedListLinks(sharedListId: Long)
    suspend fun clearProjectLinks(projectId: Long)
}
