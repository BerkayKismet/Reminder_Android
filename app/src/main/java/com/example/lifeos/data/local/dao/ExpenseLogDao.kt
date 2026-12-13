package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.lifeos.data.local.entity.ExpenseLogEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseLogDao {
    @Query("SELECT * FROM expense_logs ORDER BY loggedAt DESC, createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ExpenseLogEntity>>

    @Query(
        "SELECT * FROM expense_logs WHERE loggedAt BETWEEN :from AND :to " +
            "ORDER BY loggedAt DESC, createdAt DESC",
    )
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<ExpenseLogEntity>>

    @Query("SELECT * FROM expense_logs ORDER BY loggedAt DESC, createdAt DESC")
    suspend fun getAllLogs(): List<ExpenseLogEntity>

    @Query("SELECT * FROM expense_logs WHERE id = :id LIMIT 1")
    suspend fun getLogById(id: Long): ExpenseLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ExpenseLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<ExpenseLogEntity>)

    @Delete
    suspend fun deleteLog(log: ExpenseLogEntity)

    @Query("DELETE FROM expense_logs")
    suspend fun deleteAllLogs()
}
