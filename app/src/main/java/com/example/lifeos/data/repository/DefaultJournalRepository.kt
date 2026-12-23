package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.RecordText
import com.example.lifeos.domain.model.recordTextChange
import com.example.lifeos.domain.repository.JournalRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class DefaultJournalRepository @Inject constructor(
    private val database: TaskDatabase,
) : JournalRepository {
    private val journalEntryDao = database.journalEntryDao()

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

    override suspend fun upsertEntry(entry: JournalEntry): Long = database.withTransaction {
        val incoming = entry.toEntity()
        val stored = if (entry.id > 0) journalEntryDao.getEntryById(entry.id)
        else journalEntryDao.getEntryForDate(entry.entryDate)

        if (stored == null) {
            if (entry.id > 0) return@withTransaction entry.id
            return@withTransaction journalEntryDao.insertEntry(incoming)
        }

        val revisions = stored.toDomain().textRevisions.recordTextChange(
            previous = RecordText(stored.body),
            next = RecordText(incoming.body),
            replacedAt = System.currentTimeMillis(),
        )
        journalEntryDao.updateEntry(
            entry.copy(id = stored.id, createdAt = stored.createdAt, textRevisions = revisions).toEntity(),
        )
        stored.id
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
