package com.example.lifeos.domain

import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

data class NotesMarkdownSelection(
    val noteIds: Set<Long> = emptySet(),
    val journalDates: ClosedRange<LocalDate>? = null,
) {
    init {
        require(journalDates?.isEmpty() != true)
    }
}

object NotesMarkdown {
    fun render(
        selection: NotesMarkdownSelection,
        notes: List<Task>,
        journal: List<JournalEntry>,
    ): String? {
        val chosenNotes = notes.filter {
            it.id in selection.noteIds && it.kind == LifeItemKind.NOTE && !it.isInTrash
        }
        val chosenJournal = selection.journalDates?.let { dates ->
            journal.filter { it.entryDate in dates }.sortedBy { it.entryDate }
        }.orEmpty()
        if (chosenNotes.isEmpty() && chosenJournal.isEmpty()) return null

        return buildString {
            appendLine("# LifeOS")
            if (chosenNotes.isNotEmpty()) {
                appendLine()
                appendLine("## Notlar")
                chosenNotes.forEach { note ->
                    section("### ${heading(note.title)}", note.description)
                    note.decisionNote?.let { decision ->
                        section("#### Gündem", decision.agenda)
                        section("#### Seçenekler", decision.options)
                        section("#### Gerekçe", decision.rationale)
                        decision.decisions.forEach { section("#### Karar", it.text) }
                    }
                }
            }
            if (chosenJournal.isNotEmpty()) {
                appendLine()
                appendLine("## Günlük")
                chosenJournal.forEach { section("### ${it.entryDate}", it.body) }
            }
        }
    }

    private fun StringBuilder.section(title: String, body: String) {
        appendLine()
        appendLine(title)
        if (body.isNotBlank()) {
            appendLine()
            appendLine(body.trimEnd())
        }
    }

    private fun heading(title: String): String =
        title.lineSequence().joinToString(" ") { line ->
            buildString {
                line.forEach { char ->
                    if (char in "\\`*_{}[]()#+-.!<>|&~") append('\\')
                    append(char)
                }
            }
        }.trim()
}
