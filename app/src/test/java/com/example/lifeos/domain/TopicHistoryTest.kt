package com.example.lifeos.domain

import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.DecisionNote
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TopicHistoryTest {
    private val service = Task(
        id = 11, title = "Service", categoryId = 1, isCompleted = true, createdAt = 10,
        date = LocalDate.ofEpochDay(1),
    )
    private val decision = Task(
        id = 12, title = "Decision", categoryId = 1, kind = LifeItemKind.NOTE,
        decisionNote = DecisionNote(rationale = "Keep the service record"), createdAt = 200_000_000,
    )
    private val invoice = Attachment(
        id = 2, displayName = "Invoice.pdf", relativePath = "attachments/invoice.pdf",
        mimeType = "application/pdf", taskId = service.id, assetId = 7, createdAt = 100_000_000,
    )

    @Test
    fun historyCombinesCompletedTasksDecisionsAndAttachmentsInDateOrder() {
        val link = NoteLink(decision.id, NoteLinkKind.ASSET, 7)
        val entries = buildTopicHistory(
            NoteLinkKind.ASSET, 7, listOf(service, decision), mapOf(decision.id to decision),
            listOf(link), listOf(invoice), ZoneOffset.UTC,
        )

        assertEquals(listOf(200_000_000L, 100_000_000L, 86_400_000L), entries.map { it.date.toEpochMilli() })
        assertEquals(decision, (entries[0] as TopicHistoryEntry.Record).task)
        assertEquals(TopicHistoryEntry.File(invoice, service), entries[1])
        assertEquals(service, (entries[2] as TopicHistoryEntry.Record).task)
    }

    @Test
    fun removingTheOnlyTopicLinkHidesTheNoteAndItsFilesWithoutDeletingEither() {
        val notes = mapOf(decision.id to decision)
        val file = invoice.copy(taskId = decision.id, assetId = null)
        val link = NoteLink(decision.id, NoteLinkKind.PERSON, 7)
        val otherLinks = listOf(link.copy(kind = NoteLinkKind.PROJECT), link.copy(targetId = 8))

        fun history(kind: NoteLinkKind, links: List<NoteLink>) = buildTopicHistory(
            kind, 7, emptyList(), notes, links, listOf(file), ZoneOffset.UTC,
        )

        val before = history(NoteLinkKind.PERSON, otherLinks + link)
        assertEquals(2, before.size)
        assertTrue(history(NoteLinkKind.PERSON, otherLinks).isEmpty())
        assertEquals(file, history(NoteLinkKind.PROJECT, otherLinks).filterIsInstance<TopicHistoryEntry.File>().single().attachment)
        assertEquals(decision, notes[decision.id])
    }

    @Test
    fun missingDeletedAndUnlinkedNotesAreExcluded() {
        val deleted = decision.copy(deletedAt = 1)
        val unlinked = decision.copy(id = 13, title = "Daily note")
        val history = buildTopicHistory(
            NoteLinkKind.PROJECT, 7, emptyList(), listOf(deleted, unlinked).associateBy(Task::id),
            listOf(NoteLink(deleted.id, NoteLinkKind.PROJECT, 7), NoteLink(14, NoteLinkKind.PROJECT, 7)),
            listOf(invoice.copy(taskId = deleted.id)), ZoneOffset.UTC,
        )

        assertTrue(history.isEmpty())
    }
}
