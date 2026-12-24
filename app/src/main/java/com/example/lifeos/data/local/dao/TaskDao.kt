package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.lifeos.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TaskDao {
    @Query(
        """
        SELECT * FROM tasks
        WHERE date = :date
          AND deletedAt IS NULL
          AND isSkipped = 0
          AND kind != 'NOTE'
          AND kind != 'REMINDER'
          AND kind != 'HABIT'
        ORDER BY createdAt ASC
        """,
    )
    fun getTasksByDate(date: LocalDate): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE date = :date
          AND deletedAt IS NULL
          AND isSkipped = 0
          AND kind != 'NOTE'
          AND kind != 'REMINDER'
          AND kind != 'HABIT'
        ORDER BY createdAt ASC
        """,
    )
    suspend fun getTasksByDateSync(date: LocalDate): List<TaskEntity>

    @Query("SELECT * FROM tasks ORDER BY date ASC, createdAt ASC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query(
        """
        SELECT * FROM tasks
        WHERE isArchived = 0 AND isSkipped = 0 AND deletedAt IS NULL
        ORDER BY date ASC, createdAt ASC
        """,
    )
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE isSkipped = 0 AND deletedAt IS NULL AND (
            (:kind = 'PERSON' AND personId = :id) OR
            (:kind = 'PROJECT' AND projectId = :id) OR
            (:kind = 'ASSET' AND assetId = :id)
        )
        ORDER BY id DESC
        """,
    )
    fun observeTopicRecords(kind: String, id: Long): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE deletedAt IS NOT NULL AND NOT (isSkipped = 1 AND date IS NULL)
        ORDER BY deletedAt DESC
        """,
    )
    fun observeTrashedTasks(): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE deletedAt IS NOT NULL AND NOT (isSkipped = 1 AND date IS NULL)
        ORDER BY deletedAt DESC
        """,
    )
    suspend fun getTrashedTasks(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query(
        """
        SELECT * FROM tasks
        WHERE date BETWEEN :from AND :to
          AND deletedAt IS NULL
          AND isCompleted = 0
          AND isArchived = 0
          AND isSkipped = 0
          AND kind != 'NOTE'
          AND kind != 'HABIT'
          AND kind != 'REMINDER'
        ORDER BY date ASC, notificationTime ASC, createdAt ASC
        """,
    )
    fun getUpcomingTasks(from: LocalDate, to: LocalDate): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE date IS NOT NULL
          AND date < :before
          AND deletedAt IS NULL
          AND isCompleted = 0
          AND isArchived = 0
          AND isSkipped = 0
          AND kind != 'NOTE'
          AND kind != 'HABIT'
          AND kind != 'REMINDER'
        ORDER BY date ASC, notificationTime ASC, createdAt ASC
        """,
    )
    fun getOverdueTasks(before: LocalDate): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE seriesId = :seriesId")
    suspend fun getTasksBySeriesId(seriesId: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Query(
        """
        SELECT * FROM tasks
        WHERE hasNotification = 1
          AND deletedAt IS NULL
          AND isCompleted = 0
          AND isArchived = 0
          AND isSkipped = 0
          AND date IS NOT NULL
          AND date >= :from
          AND kind != 'NOTE'
        """,
    )
    suspend fun getSchedulableTasks(from: LocalDate): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id AND NOT EXISTS (SELECT 1 FROM attachments WHERE taskId = :id)")
    suspend fun deleteUnattachedTask(id: Long): Int

    @Query("DELETE FROM tasks WHERE seriesId = :seriesId")
    suspend fun deleteBySeriesId(seriesId: Long)

    @Query("SELECT id FROM tasks WHERE seriesId = :seriesId")
    suspend fun getTaskIdsBySeriesId(seriesId: Long): List<Long>

    @Query("UPDATE tasks SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun updateDeletedAt(id: Long, deletedAt: Long?)

    @Query("UPDATE tasks SET deletedAt = :deletedAt WHERE seriesId = :seriesId")
    suspend fun updateDeletedAtBySeriesId(seriesId: Long, deletedAt: Long?)

    @Query("DELETE FROM tasks WHERE deletedAt IS NOT NULL AND deletedAt <= :expireBefore")
    suspend fun purgeExpiredTrash(expireBefore: Long): Int

    @Query("UPDATE tasks SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean)

    @Query("UPDATE tasks SET isArchived = :isArchived WHERE id = :id")
    suspend fun updateTaskArchived(id: Long, isArchived: Boolean)

    @Query("UPDATE tasks SET manualOrder = :manualOrder WHERE id = :id")
    suspend fun updateManualOrder(id: Long, manualOrder: Int)

    @Query(
        """
        SELECT COALESCE(MAX(manualOrder), -1) FROM tasks
        WHERE date = :date AND deletedAt IS NULL
        """,
    )
    suspend fun getMaxManualOrder(date: LocalDate): Int

    @Query(
        """
        SELECT COALESCE(MAX(manualOrder), -1) FROM tasks
        WHERE date IS NULL AND deletedAt IS NULL
        """,
    )
    suspend fun getMaxManualOrderUndated(): Int

    @Query(
        """
        SELECT * FROM tasks
        WHERE isRepeating = 1 AND id = seriesId AND isArchived = 0 AND deletedAt IS NULL
        """,
    )
    suspend fun getRepeatingSeriesAnchors(): List<TaskEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM tasks WHERE seriesId = :seriesId AND date = :date)")
    suspend fun hasOccurrence(seriesId: Long, date: LocalDate): Boolean

    @Query("SELECT * FROM tasks WHERE seriesId = :seriesId AND date = :date LIMIT 1")
    suspend fun getOccurrence(seriesId: Long, date: LocalDate): TaskEntity?

    @Query(
        """
        SELECT DISTINCT date FROM tasks
        WHERE date BETWEEN :startDate AND :endDate
          AND deletedAt IS NULL
          AND isArchived = 0
          AND isSkipped = 0
          AND kind = 'TASK'
        """,
    )
    suspend fun getTaskDatesInRange(startDate: LocalDate, endDate: LocalDate): List<LocalDate>

    @Query(
        """
        SELECT * FROM tasks
        WHERE date <= :endDate
          AND (date >= :startDate OR planTime IS NOT NULL OR allDayEventDays IS NOT NULL)
          AND deletedAt IS NULL
          AND isArchived = 0
          AND isSkipped = 0
          AND kind = 'EVENT'
        """,
    )
    suspend fun getEventsStartingBy(startDate: LocalDate, endDate: LocalDate): List<TaskEntity>

    @Query("UPDATE tasks SET seriesId = :seriesId WHERE id = :id")
    suspend fun updateSeriesId(id: Long, seriesId: Long)

    @Query(
        """
        SELECT COUNT(*) FROM tasks
        WHERE date = :date
          AND deletedAt IS NULL
          AND isArchived = 0
          AND isSkipped = 0
          AND kind != 'NOTE'
          AND kind != 'HABIT'
        """,
    )
    suspend fun countTasksOn(date: LocalDate): Int

    @Query(
        """
        SELECT COUNT(*) FROM tasks
        WHERE date = :date
          AND deletedAt IS NULL
          AND isCompleted = 1
          AND isArchived = 0
          AND isSkipped = 0
          AND kind != 'NOTE'
          AND kind != 'HABIT'
        """,
    )
    suspend fun countCompletedOn(date: LocalDate): Int

    @Query(
        """
        SELECT COUNT(*) FROM tasks
        WHERE date BETWEEN :from AND :to
          AND deletedAt IS NULL
          AND isArchived = 0
          AND isSkipped = 0
          AND kind != 'NOTE'
          AND kind != 'HABIT'
        """,
    )
    suspend fun countTasksBetween(from: LocalDate, to: LocalDate): Int

    @Query(
        """
        SELECT COUNT(*) FROM tasks
        WHERE date BETWEEN :from AND :to
          AND deletedAt IS NULL
          AND isCompleted = 1
          AND isArchived = 0
          AND isSkipped = 0
          AND kind != 'NOTE'
          AND kind != 'HABIT'
        """,
    )
    suspend fun countCompletedBetween(from: LocalDate, to: LocalDate): Int

    @Query(
        """
        SELECT DISTINCT date FROM tasks
        WHERE isCompleted = 1
          AND deletedAt IS NULL
          AND isArchived = 0
          AND date <= :until
        ORDER BY date DESC
        """,
    )
    suspend fun getCompletedDates(until: LocalDate): List<LocalDate>

    @Query(
        """
        SELECT * FROM tasks
        WHERE kind = 'HABIT' AND isArchived = 0 AND deletedAt IS NULL
        ORDER BY manualOrder ASC, createdAt ASC
        """,
    )
    fun observeActiveHabits(): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE kind = 'HABIT' AND isArchived = 0 AND deletedAt IS NULL
        ORDER BY manualOrder ASC, createdAt ASC
        """,
    )
    suspend fun getActiveHabits(): List<TaskEntity>

    @Query(
        """
        SELECT * FROM tasks
        WHERE date = :date
          AND deletedAt IS NULL
          AND isArchived = 0
          AND isSkipped = 0
          AND kind != 'HABIT'
          AND kind != 'NOTE'
        ORDER BY notificationTime ASC, manualOrder ASC, createdAt ASC
        """,
    )
    fun observeNonHabitItemsForDate(date: LocalDate): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE kind = 'NOTE' AND isArchived = 0 AND deletedAt IS NULL
        ORDER BY isNotePinned DESC, createdAt DESC, id DESC
        """,
    )
    fun observeInboxNotes(): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE kind = 'NOTE' AND isArchived = 0 AND deletedAt IS NULL
        ORDER BY isNotePinned DESC, createdAt DESC, id DESC
        """,
    )
    suspend fun getInboxNotes(): List<TaskEntity>

    @Query(
        """
        SELECT * FROM tasks
        WHERE date IS NULL
          AND kind = 'TASK'
          AND deletedAt IS NULL
          AND isCompleted = 0
          AND isArchived = 0
          AND isSkipped = 0
        ORDER BY createdAt DESC
        """,
    )
    fun observeUndatedInbox(): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE date IS NULL
          AND kind = 'TASK'
          AND deletedAt IS NULL
          AND isCompleted = 0
          AND isArchived = 0
          AND isSkipped = 0
        ORDER BY createdAt DESC
        """,
    )
    suspend fun getUndatedInbox(): List<TaskEntity>

    @Query(
        """
        SELECT * FROM tasks
        WHERE kind = 'REMINDER'
          AND deletedAt IS NULL
          AND isArchived = 0
          AND isSkipped = 0
          AND isCompleted = 0
          AND contextTrigger IN ('ARRIVE', 'EXIT', 'WIFI', 'BLUETOOTH')
        ORDER BY createdAt DESC
        """,
    )
    fun observeContextReminders(): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE kind = 'REMINDER'
          AND deletedAt IS NULL
          AND isArchived = 0
          AND isSkipped = 0
          AND isCompleted = 0
          AND (
            contextTrigger IN ('ARRIVE', 'EXIT')
            OR (
              contextTrigger = 'WIFI'
              AND wifiSsid IS NOT NULL
            )
            OR (
              contextTrigger = 'BLUETOOTH'
              AND bluetoothName IS NOT NULL
            )
          )
        ORDER BY createdAt DESC
        """,
    )
    suspend fun getSchedulableContextReminders(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE personId = :personId AND deletedAt IS NULL")
    suspend fun getTasksByPersonId(personId: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE assetId = :assetId AND deletedAt IS NULL")
    suspend fun getTasksByAssetId(assetId: Long): List<TaskEntity>

    @Query("UPDATE tasks SET personId = NULL WHERE personId = :personId")
    suspend fun clearPersonLinks(personId: Long)

    @Query("UPDATE tasks SET personId = :toPersonId WHERE personId = :fromPersonId")
    suspend fun reassignPersonLinks(fromPersonId: Long, toPersonId: Long)

    @Query("UPDATE tasks SET assetId = NULL WHERE assetId = :assetId")
    suspend fun clearAssetLinks(assetId: Long)

    @Query("SELECT * FROM tasks WHERE sharedListId = :sharedListId AND deletedAt IS NULL")
    suspend fun getTasksBySharedListId(sharedListId: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE projectId = :projectId AND deletedAt IS NULL")
    suspend fun getTasksByProjectId(projectId: Long): List<TaskEntity>

    @Query("UPDATE tasks SET sharedAssignmentJson = :assignment WHERE id = :taskId")
    suspend fun updateSharedAssignment(taskId: Long, assignment: String?)

    @Query("UPDATE tasks SET sharedListId = NULL, sharedAssignmentJson = NULL, shoppingItemJson = NULL, sharedRowReceivedAt = NULL, sharedCompletionJson = NULL WHERE sharedListId = :sharedListId")
    suspend fun clearSharedListLinks(sharedListId: Long)

    @Query("UPDATE tasks SET projectId = NULL WHERE projectId = :projectId")
    suspend fun clearProjectLinks(projectId: Long)
}
