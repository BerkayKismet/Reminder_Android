package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.ExpenseLog
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface ExpenseRepository {
    fun observeRecent(limit: Int = 40): Flow<List<ExpenseLog>>
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<ExpenseLog>>
    suspend fun getAllLogs(): List<ExpenseLog>
    suspend fun getLogById(id: Long): ExpenseLog?
    suspend fun insertLog(log: ExpenseLog): Long
    suspend fun deleteLog(log: ExpenseLog)
    suspend fun replaceAllLogs(logs: List<ExpenseLog>)
}
