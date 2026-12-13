package com.example.lifeos.data.repository

import com.example.lifeos.data.local.dao.ExpenseLogDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.repository.ExpenseRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class DefaultExpenseRepository @Inject constructor(
    private val expenseLogDao: ExpenseLogDao,
) : ExpenseRepository {

    override fun observeRecent(limit: Int): Flow<List<ExpenseLog>> =
        expenseLogDao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<ExpenseLog>> =
        expenseLogDao.observeBetween(from, to).map { list -> list.map { it.toDomain() } }

    override suspend fun getAllLogs(): List<ExpenseLog> =
        expenseLogDao.getAllLogs().map { it.toDomain() }

    override suspend fun getLogById(id: Long): ExpenseLog? =
        expenseLogDao.getLogById(id)?.toDomain()

    override suspend fun insertLog(log: ExpenseLog): Long =
        expenseLogDao.insertLog(log.toEntity())

    override suspend fun deleteLog(log: ExpenseLog) {
        expenseLogDao.deleteLog(log.toEntity())
    }

    override suspend fun replaceAllLogs(logs: List<ExpenseLog>) {
        expenseLogDao.deleteAllLogs()
        if (logs.isNotEmpty()) {
            expenseLogDao.insertLogs(logs.map { it.toEntity() })
        }
    }
}
