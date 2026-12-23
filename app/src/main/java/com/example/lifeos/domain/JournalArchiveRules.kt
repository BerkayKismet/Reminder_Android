package com.example.lifeos.domain

import com.example.lifeos.domain.model.JournalEntry
import java.time.format.DateTimeFormatter

object JournalArchiveRules {
    val displayDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.uuuu")

    fun search(entries: List<JournalEntry>, query: String): List<JournalEntry> {
        val term = query.trim()
        return entries.filter { entry ->
            term.isEmpty() ||
                entry.entryDate.toString().contains(term) ||
                entry.entryDate.format(displayDate).contains(term) ||
                SearchTextRules.contains(entry.body, term)
        }.sortedByDescending { it.entryDate }
    }

    fun templateBody(questions: String): String =
        questions.lineSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .joinToString("\n\n")

    fun canUseTemplate(entryId: Long, body: String): Boolean = entryId == 0L && body.isBlank()
}
