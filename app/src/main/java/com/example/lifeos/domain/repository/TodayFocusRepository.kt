package com.example.lifeos.domain.repository

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface TodayFocusRepository {
    fun observePinnedIds(date: LocalDate): Flow<List<Long>>
    suspend fun savePinnedIds(date: LocalDate, taskIds: List<Long>)
}
