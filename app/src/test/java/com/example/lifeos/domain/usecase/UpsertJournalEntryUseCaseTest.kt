package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.repository.JournalRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UpsertJournalEntryUseCaseTest {

    @Test
    fun insert_createsEntryForDate() = runBlocking {
        val repo = FakeJournalRepository()
        val useCase = UpsertJournalEntryUseCase(repo)
        val saved = useCase(
            UpsertJournalEntryParams(
                entryDate = LocalDate.of(2026, 12, 10),
                body = " Bugün iyi geçti ",
            ),
        )
        assertNotNull(saved)
        assertEquals("Bugün iyi geçti", saved!!.body)
        assertEquals(1, repo.entries.size)
    }

    @Test
    fun upsert_sameDate_updatesExisting() = runBlocking {
        val repo = FakeJournalRepository()
        val useCase = UpsertJournalEntryUseCase(repo)
        useCase(UpsertJournalEntryParams(entryDate = LocalDate.of(2026, 12, 10), body = "İlk"))
        val second = useCase(
            UpsertJournalEntryParams(entryDate = LocalDate.of(2026, 12, 10), body = "İkinci"),
        )
        assertNotNull(second)
        assertEquals(1, repo.entries.size)
        assertEquals("İkinci", repo.entries.single().body)
    }

    @Test
    fun editingPastDateUpdatesOnlyItsEntry() = runBlocking {
        val repo = FakeJournalRepository()
        val upsert = UpsertJournalEntryUseCase(repo)
        val recentDate = LocalDate.of(2026, 12, 10)
        val pastDate = LocalDate.of(2024, 6, 15)
        val recent = upsert(UpsertJournalEntryParams(entryDate = recentDate, body = "Yeni kayıt"))
        val past = upsert(UpsertJournalEntryParams(entryDate = pastDate, body = "Eski kayıt"))

        val edited = upsert(UpsertJournalEntryParams(entryDate = pastDate, body = "Düzenlendi"))

        assertEquals(past?.id, edited?.id)
        assertEquals(pastDate, edited?.entryDate)
        assertEquals("Düzenlendi", repo.getEntryForDate(pastDate)?.body)
        assertEquals(recent, repo.getEntryForDate(recentDate))
        assertEquals(2, repo.entries.size)
    }

    @Test
    fun blankBody_returnsNull() = runBlocking {
        val useCase = UpsertJournalEntryUseCase(FakeJournalRepository())
        val saved = useCase(UpsertJournalEntryParams(body = "   "))
        assertNull(saved)
    }

    private class FakeJournalRepository : JournalRepository {
        val entries = mutableListOf<JournalEntry>()
        private var nextId = 1L

        override fun observeEntryForDate(date: LocalDate): Flow<JournalEntry?> =
            flowOf(entries.find { it.entryDate == date })

        override fun observeRecentEntries(limit: Int): Flow<List<JournalEntry>> =
            flowOf(entries.take(limit))

        override suspend fun getAllEntries(): List<JournalEntry> = entries.toList()

        override suspend fun getEntryById(id: Long): JournalEntry? = entries.find { it.id == id }

        override suspend fun getEntryForDate(date: LocalDate): JournalEntry? =
            entries.find { it.entryDate == date }

        override suspend fun upsertEntry(entry: JournalEntry): Long {
            return if (entry.id > 0) {
                val index = entries.indexOfFirst { it.id == entry.id }
                if (index >= 0) entries[index] = entry else entries += entry
                entry.id
            } else {
                val id = nextId++
                entries += entry.copy(id = id)
                id
            }
        }

        override suspend fun deleteEntry(entry: JournalEntry) {
            entries.removeAll { it.id == entry.id }
        }

        override suspend fun replaceAllEntries(entries: List<JournalEntry>) {
            this.entries.clear()
            this.entries.addAll(entries)
        }
    }
}
