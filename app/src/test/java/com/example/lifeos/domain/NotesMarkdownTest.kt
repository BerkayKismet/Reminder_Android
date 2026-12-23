package com.example.lifeos.domain

import com.example.lifeos.domain.model.DecisionEntry
import com.example.lifeos.domain.model.DecisionNote
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesMarkdownTest {
    private val day = LocalDate.of(2026, 12, 20)

    @Test
    fun exportsOnlyExplicitNotesIncludingAnExplicitlySelectedPrivateArchivedNote() {
        val privateNote = note(1, "Özel [başlık]").copy(isPrivate = true, isArchived = true)
        val notes = listOf(
            privateNote,
            note(2, "hidden private").copy(isPrivate = true),
            note(3, "hidden public"),
            note(4, "trashed").copy(deletedAt = 1L),
            note(5, "other kind").copy(kind = LifeItemKind.TASK),
        )

        val markdown = checkNotNull(
            NotesMarkdown.render(NotesMarkdownSelection(setOf(1, 4, 5)), notes, listOf(entry(0))),
        )

        assertTrue(markdown.contains("### Özel \\[başlık\\]"))
        assertTrue(markdown.contains("**Özel [başlık]**"))
        listOf("hidden private", "hidden public", "trashed", "other kind", "journal 0").forEach {
            assertFalse(markdown.contains(it))
        }
    }

    @Test
    fun exportsJournalRangeInclusivelyAndInDateOrder() {
        val selection = NotesMarkdownSelection(journalDates = day..day.plusDays(1))
        val journal = listOf(entry(2), entry(1), entry(-1), entry(0))

        val markdown = checkNotNull(NotesMarkdown.render(selection, listOf(note(1, "omitted")), journal))

        assertTrue(markdown.contains("journal 0") && markdown.contains("journal 1"))
        assertTrue(markdown.indexOf("journal 0") < markdown.indexOf("journal 1"))
        listOf("journal -1", "journal 2", "omitted").forEach { assertFalse(markdown.contains(it)) }
    }

    @Test
    fun returnsNoDocumentForEmptySelectionOrRangeWithNoEntries() {
        assertNull(NotesMarkdown.render(NotesMarkdownSelection(), listOf(note(1, "safe")), listOf(entry(0))))
        assertNull(NotesMarkdown.render(NotesMarkdownSelection(journalDates = day..day), emptyList(), listOf(entry(1))))
    }

    @Test
    fun preservesStructuredDecisionTextFromSelectedNote() {
        val decision = DecisionNote(agenda = "Gündem metni", decisions = listOf(DecisionEntry("1", "Karar metni")))
        val note = note(1, "Toplantı").copy(decisionNote = decision)
        val markdown = checkNotNull(NotesMarkdown.render(NotesMarkdownSelection(setOf(1)), listOf(note), emptyList()))

        assertTrue(markdown.contains("Gündem metni"))
        assertTrue(markdown.contains("Karar metni"))
    }

    private fun note(id: Long, title: String) = Task(
        id = id, title = title, description = "**$title**", categoryId = 1, kind = LifeItemKind.NOTE,
    )

    private fun entry(offset: Long) = JournalEntry(entryDate = day.plusDays(offset), body = "journal $offset")
}
