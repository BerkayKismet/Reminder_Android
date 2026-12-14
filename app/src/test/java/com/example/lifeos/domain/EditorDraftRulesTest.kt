package com.example.lifeos.domain

import com.example.lifeos.domain.model.JournalEditorDraft
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.TaskEditorDraft
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EditorDraftRulesTest {

    @Test
    fun meaningfulTaskDraft_requiresContent() {
        assertFalse(EditorDraftRules.isMeaningfulTaskDraft(TaskEditorDraft()))
        assertTrue(
            EditorDraftRules.isMeaningfulTaskDraft(TaskEditorDraft(title = "Ara")),
        )
        assertTrue(
            EditorDraftRules.isMeaningfulTaskDraft(
                TaskEditorDraft(subtasks = listOf(SubTask(title = "Adım"))),
            ),
        )
    }

    @Test
    fun matchesTaskEditor_byEditingId() {
        val draft = TaskEditorDraft(editingTaskId = 7L, title = "x")
        assertTrue(EditorDraftRules.matchesTaskEditor(draft, 7L))
        assertFalse(EditorDraftRules.matchesTaskEditor(draft, null))
        assertTrue(
            EditorDraftRules.matchesTaskEditor(
                TaskEditorDraft(editingTaskId = null, title = "yeni"),
                null,
            ),
        )
    }

    @Test
    fun meaningfulJournalDraft_ignoresUnchangedSavedBody() {
        assertFalse(EditorDraftRules.isMeaningfulJournalDraft("  aynı  ", "aynı"))
        assertTrue(EditorDraftRules.isMeaningfulJournalDraft("yeni", "eski"))
        assertFalse(EditorDraftRules.isMeaningfulJournalDraft("   "))
    }

    @Test
    fun matchesJournalEditor_byIdAndDate() {
        val draft = JournalEditorDraft(
            entryId = 2L,
            entryDate = LocalDate.of(2026, 3, 10),
            body = "not",
        )
        assertTrue(
            EditorDraftRules.matchesJournalEditor(
                draft,
                entryId = 2L,
                entryDate = LocalDate.of(2026, 3, 10),
            ),
        )
        assertFalse(
            EditorDraftRules.matchesJournalEditor(
                draft,
                entryId = 2L,
                entryDate = LocalDate.of(2026, 3, 11),
            ),
        )
    }
}
