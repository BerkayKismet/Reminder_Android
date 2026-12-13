package com.example.lifeos.data.repository

import com.example.lifeos.data.local.dao.JournalEntryDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.repository.JournalRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class DefaultJournalRepository @Inject constructor(
    private val journalEntryDao: JournalEntryDao,
) : JournalRepository {

    override fun observeEntryForDate(date: LocalDate): Flow<JournalEntry?> =
        journalEntryDao.observeEntryForDate(date).map { it?.toDomain() }

    override fun observeRecentEntries(limit: Int): Flow<List<JournalEntry>> =
        journalEntryDao.observeRecentEntries(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun getAllEntries(): List<JournalEntry> =
        journalEntryDao.getAllEntries().map { it.toDomain() }

    override suspend fun getEntryById(id: Long): JournalEntry? =
        journalEntryDao.getEntryById(id)?.toDomain()

    override suspend fun getEntryForDate(date: LocalDate): JournalEntry? =
        journalEntryDao.getEntryForDate(date)?.toDomain()

    override suspend fun upsertEntry(entry: JournalEntry): Long {
        return if (entry.id > 0) {
            journalEntryDao.updateEntry(entry.toEntity())
            entry.id
        } else {
            val existing = journalEntryDao.getEntryForDate(entry.entryDate)
            if (existing != null) {
                journalEntryDao.updateEntry(
                    entry.copy(id = existing.id, createdAt = existing.createdAt).toEntity(),
                )
                existing.id
            } else {
                journalEntryDao.insertEntry(entry.toEntity())
            }
        }
    }

    override suspend fun deleteEntry(entry: JournalEntry) {
        journalEntryDao.deleteEntry(entry.toEntity())
    }

    override suspend fun replaceAllEntries(entries: List<JournalEntry>) {
        journalEntryDao.deleteAllEntries()
        if (entries.isNotEmpty()) {
            journalEntryDao.insertEntries(entries.map { it.toEntity() })
        }
    }
}
