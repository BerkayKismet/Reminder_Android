package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.repository.JournalRepository
import java.time.LocalDate
import javax.inject.Inject

data class UpsertJournalEntryParams(
    val id: Long = 0,
    val entryDate: LocalDate = LocalDate.now(),
    val body: String,
)

class UpsertJournalEntryUseCase @Inject constructor(
    private val journalRepository: JournalRepository,
) {
    suspend operator fun invoke(params: UpsertJournalEntryParams): JournalEntry? {
        val body = params.body.trim()
        if (body.isEmpty()) return null
        val now = System.currentTimeMillis()
        val existingForDate = journalRepository.getEntryForDate(params.entryDate)
        val base = when {
            params.id > 0 -> journalRepository.getEntryById(params.id)
            existingForDate != null -> existingForDate
            else -> null
        }
        val entry = if (base != null) {
            base.copy(
                body = body,
                entryDate = params.entryDate,
                updatedAt = now,
            )
        } else {
            JournalEntry(
                entryDate = params.entryDate,
                body = body,
                createdAt = now,
                updatedAt = now,
            )
        }
        val id = journalRepository.upsertEntry(entry)
        return journalRepository.getEntryById(id)
            ?: entry.copy(id = id)
    }
}
