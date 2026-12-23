package com.example.lifeos.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.NotesMarkdown
import com.example.lifeos.domain.NotesMarkdownSelection
import com.example.lifeos.domain.model.Notebook
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.JournalRepository
import com.example.lifeos.domain.repository.MarkdownDocumentWriter
import com.example.lifeos.domain.repository.NotebookRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class NotebooksUiState(
    val notebooks: List<Notebook> = emptyList(),
    val notes: List<Task> = emptyList(),
)

internal enum class NotebookOperation {
    IDLE, BUSY, PICK_DOCUMENT, AWAITING_DOCUMENT, FAILED, EXPORTED, EMPTY_EXPORT
}

@HiltViewModel
class NotebookViewModel @Inject constructor(
    private val repository: NotebookRepository,
    private val journalRepository: JournalRepository,
    private val writer: MarkdownDocumentWriter,
) : ViewModel() {
    internal val state = combine(repository.observeNotebooks(), repository.observeNotes(), ::NotebooksUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotebooksUiState())

    private val mutableOperation = MutableStateFlow(NotebookOperation.IDLE)
    internal val operation = mutableOperation.asStateFlow()
    private var pendingMarkdown: String? = null

    internal fun create(title: String, onSaved: () -> Unit) = runOperation {
        repository.createNotebook(title)
        onSaved()
    }

    internal fun move(noteId: Long, notebookId: Long?, onSaved: () -> Unit) = runOperation {
        repository.moveNote(noteId, notebookId)
        onSaved()
    }

    internal fun remove(notebookId: Long, destinationId: Long?, onSaved: () -> Unit) = runOperation {
        repository.removeNotebook(notebookId, destinationId)
        onSaved()
    }

    internal fun pin(noteId: Long, pinned: Boolean) = runOperation {
        repository.setPinned(noteId, pinned)
    }

    internal fun prepareExport(selection: NotesMarkdownSelection) {
        val selectedNotes = state.value.notes.filter { it.id in selection.noteIds }
        runOperation {
            val journal = if (selection.journalDates == null) emptyList() else journalRepository.getAllEntries()
            pendingMarkdown = NotesMarkdown.render(selection, selectedNotes, journal)
            mutableOperation.value = if (pendingMarkdown == null) {
                NotebookOperation.EMPTY_EXPORT
            } else {
                NotebookOperation.PICK_DOCUMENT
            }
        }
    }

    internal fun onDocumentPickerOpened() {
        mutableOperation.value = NotebookOperation.AWAITING_DOCUMENT
    }

    internal fun onDocumentPickerFailed() {
        pendingMarkdown = null
        mutableOperation.value = NotebookOperation.FAILED
    }

    internal fun onDocumentResult(uri: String?) {
        val markdown = pendingMarkdown
        pendingMarkdown = null
        mutableOperation.value = NotebookOperation.IDLE
        if (uri == null || markdown == null) return
        runOperation {
            writer.write(uri, markdown)
            mutableOperation.value = NotebookOperation.EXPORTED
        }
    }

    internal fun clearStatus() {
        if (mutableOperation.value !in setOf(NotebookOperation.BUSY, NotebookOperation.PICK_DOCUMENT, NotebookOperation.AWAITING_DOCUMENT)) {
            mutableOperation.value = NotebookOperation.IDLE
        }
    }

    private fun runOperation(block: suspend () -> Unit) {
        if (mutableOperation.value in setOf(NotebookOperation.BUSY, NotebookOperation.PICK_DOCUMENT, NotebookOperation.AWAITING_DOCUMENT)) return
        mutableOperation.value = NotebookOperation.BUSY
        viewModelScope.launch {
            try {
                block()
                if (mutableOperation.value == NotebookOperation.BUSY) {
                    mutableOperation.value = NotebookOperation.IDLE
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableOperation.value = NotebookOperation.FAILED
            }
        }
    }
}
