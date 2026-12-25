package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.JournalEntry
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface JournalRepository {
    fun observeEntryForDate(date: LocalDate): Flow<JournalEntry?>
    suspend fun getAllEntries(): List<JournalEntry>
    suspend fun getEntryById(id: Long): JournalEntry?
    suspend fun getEntryForDate(date: LocalDate): JournalEntry?
    suspend fun upsertEntry(entry: JournalEntry): Long
    suspend fun replaceAllEntries(entries: List<JournalEntry>)
}
