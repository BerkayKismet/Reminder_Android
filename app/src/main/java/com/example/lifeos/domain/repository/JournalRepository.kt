package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.JournalEntry
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface JournalRepository {
    fun observeEntryForDate(date: LocalDate): Flow<JournalEntry?>
    fun observeRecentEntries(limit: Int = 30): Flow<List<JournalEntry>>
    suspend fun getAllEntries(): List<JournalEntry>
    suspend fun getEntryById(id: Long): JournalEntry?
    suspend fun getEntryForDate(date: LocalDate): JournalEntry?
    suspend fun upsertEntry(entry: JournalEntry): Long
    suspend fun deleteEntry(entry: JournalEntry)
    suspend fun replaceAllEntries(entries: List<JournalEntry>)
}
