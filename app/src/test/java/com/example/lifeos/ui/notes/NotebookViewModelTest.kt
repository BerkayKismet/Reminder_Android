package com.example.lifeos.ui.notes

import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.Notebook
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.JournalRepository
import com.example.lifeos.domain.repository.MarkdownDocumentWriter
import com.example.lifeos.domain.repository.NotebookRepository
import com.example.lifeos.ui.MainDispatcherRule
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NotebookViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val notebooks = Notebooks()
    // ViewModel kurulurken Main dispatcher gerekir; kural kurulduktan sonra oluşturulmalı.
    private val viewModel by lazy { NotebookViewModel(notebooks, NoJournal(), Writer()) }

    @Test
    fun failedCreateDoesNotReportSavedAndCanBeRetried() {
        var saved = 0
        notebooks.fail = true

        viewModel.create("İş") { saved++ }
        assertEquals(NotebookOperation.FAILED, viewModel.operation.value)
        assertEquals(0, saved)

        notebooks.fail = false
        viewModel.create("İş") { saved++ }
        assertEquals(NotebookOperation.IDLE, viewModel.operation.value)
        assertEquals(1, saved)
        assertEquals(listOf("İş"), notebooks.created)
    }

    @Test
    fun pickerStateBlocksOtherWritesUntilResult() {
        viewModel.onDocumentPickerOpened()

        viewModel.create("İş") {}
        viewModel.clearStatus()

        assertEquals(NotebookOperation.AWAITING_DOCUMENT, viewModel.operation.value)
        assertEquals(emptyList<String>(), notebooks.created)

        viewModel.onDocumentResult(null)
        assertEquals(NotebookOperation.IDLE, viewModel.operation.value)
    }

    private class Notebooks : NotebookRepository {
        var fail = false
        val created = mutableListOf<String>()

        override suspend fun createNotebook(title: String) {
            if (fail) throw IOException("disk")
            created += title
        }

        override fun observeNotebooks(): Flow<List<Notebook>> = flowOf(emptyList())
        override fun observeNotes(): Flow<List<Task>> = flowOf(emptyList())
        override suspend fun getNotebooks(): List<Notebook> = emptyList()
        override suspend fun moveNote(noteId: Long, notebookId: Long?) = Unit
        override suspend fun setPinned(noteId: Long, pinned: Boolean) = Unit
        override suspend fun removeNotebook(notebookId: Long, destinationId: Long?) = Unit
        override suspend fun replaceNotebooks(notebooks: List<Notebook>) = Unit
    }

    private class Writer : MarkdownDocumentWriter {
        override suspend fun write(uri: String, markdown: String) = Unit
    }

    private class NoJournal : JournalRepository {
        override suspend fun getAllEntries(): List<JournalEntry> = emptyList()
        override fun observeEntryForDate(date: LocalDate): Flow<JournalEntry?> = emptyFlow()
        override fun observeRecentEntries(limit: Int): Flow<List<JournalEntry>> = emptyFlow()
        override suspend fun getEntryById(id: Long): JournalEntry? = null
        override suspend fun getEntryForDate(date: LocalDate): JournalEntry? = null
        override suspend fun upsertEntry(entry: JournalEntry): Long = error("unused")
        override suspend fun deleteEntry(entry: JournalEntry) = error("unused")
        override suspend fun replaceAllEntries(entries: List<JournalEntry>) = error("unused")
    }
}
