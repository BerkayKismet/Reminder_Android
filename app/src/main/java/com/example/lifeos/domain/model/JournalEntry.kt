package com.example.lifeos.domain.model

import java.time.LocalDate

/**
 * Günlük yansıma (Faz K). NOTE inbox’tan ayrı; [entryDate] gününe bağlı.
 */
data class JournalEntry(
    val id: Long = 0,
    val entryDate: LocalDate,
    val body: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val textRevisions: List<TextRevision> = emptyList(),
)
