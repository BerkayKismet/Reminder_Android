package com.example.lifeos.ui.journal

import com.example.lifeos.domain.model.JournalEditorDraft
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.repository.EditorDraftRepository
import com.example.lifeos.domain.repository.JournalRepository
import com.example.lifeos.domain.repository.JournalTemplateRepository
import com.example.lifeos.domain.usecase.UpsertJournalEntryUseCase
import com.example.lifeos.ui.MainDispatcherRule
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class JournalViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val journal = Journal()
    private val drafts = Drafts()
    private val messages = UserMessageCenter()
    private val viewModel =
        JournalViewModel(journal, UpsertJournalEntryUseCase(journal), drafts, Templates(), messages)
    private val state get() = viewModel.uiState.value

    @Test
    fun typedTextIsDraftedAndSaveClearsIt() {
        viewModel.onAction(JournalUserAction.Show)
        viewModel.onAction(JournalUserAction.BodyChanged("Bugün iyi"))
        assertEquals("Bugün iyi", drafts.journalDraft.value?.body)

        viewModel.onAction(JournalUserAction.Save)

        assertEquals("Bugün iyi", journal.entries.single().body)
        assertNull(drafts.journalDraft.value)
        assertFalse(state.visible)
        assertEquals(TaskUserMessage.JournalSaved, messages.message.value)
    }

    @Test
    fun failedSaveKeepsTextAndCanBeRetried() {
        viewModel.onAction(JournalUserAction.Show)
        viewModel.onAction(JournalUserAction.BodyChanged("metin"))
        journal.fail = true

        viewModel.onAction(JournalUserAction.Save)
        assertTrue(state.failed)
        assertFalse(state.busy)
        assertEquals("metin", state.body)

        journal.fail = false
        viewModel.onAction(JournalUserAction.Save)
        assertEquals("metin", journal.entries.single().body)
    }

    @Test
    fun hidingDiscardsUnsavedDraft() {
        viewModel.onAction(JournalUserAction.Show)
        viewModel.onAction(JournalUserAction.BodyChanged("vazgeç"))

        viewModel.onAction(JournalUserAction.Hide)

        assertNull(drafts.journalDraft.value)
        assertEquals(JournalEditorUiState(), state)
    }

    private class Journal : JournalRepository {
        val entries = mutableListOf<JournalEntry>()
        var fail = false

        override suspend fun getEntryForDate(date: java.time.LocalDate) = entries.find { it.entryDate == date }
        override suspend fun getEntryById(id: Long) = entries.find { it.id == id }
        override suspend fun getAllEntries() = entries.toList()
        override suspend fun upsertEntry(entry: JournalEntry): Long {
            if (fail) throw IOException("disk")
            entries.removeAll { it.entryDate == entry.entryDate }
            entries += entry.copy(id = 1)
            return 1
        }

        override fun observeEntryForDate(date: java.time.LocalDate): Flow<JournalEntry?> = emptyFlow()
        override fun observeRecentEntries(limit: Int): Flow<List<JournalEntry>> = emptyFlow()
        override suspend fun deleteEntry(entry: JournalEntry) = error("unused")
        override suspend fun replaceAllEntries(entries: List<JournalEntry>) = error("unused")
    }

    private class Drafts : EditorDraftRepository {
        override val taskDraft: Flow<TaskEditorDraft?> = emptyFlow()
        override val journalDraft = MutableStateFlow<JournalEditorDraft?>(null)

        override suspend fun saveJournalDraft(draft: JournalEditorDraft) {
            journalDraft.value = draft
        }

        override suspend fun clearJournalDraft() {
            journalDraft.value = null
        }

        override suspend fun saveTaskDraft(draft: TaskEditorDraft) = error("unused")
        override suspend fun clearTaskDraft() = error("unused")
    }

    private class Templates : JournalTemplateRepository {
        override suspend fun getQuestions() = ""
        override suspend fun saveQuestions(questions: String) = Unit
    }
}
