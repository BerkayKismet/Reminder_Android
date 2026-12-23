package com.example.lifeos.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.EditorDraftRules
import com.example.lifeos.domain.JournalArchiveRules
import com.example.lifeos.domain.model.JournalEditorDraft
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.TextRevision
import com.example.lifeos.domain.repository.EditorDraftRepository
import com.example.lifeos.domain.repository.JournalRepository
import com.example.lifeos.domain.repository.JournalTemplateRepository
import com.example.lifeos.domain.usecase.UpsertJournalEntryParams
import com.example.lifeos.domain.usecase.UpsertJournalEntryUseCase
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JournalEditorUiState(
    val visible: Boolean = false,
    val showArchive: Boolean = false,
    val entries: List<JournalEntry> = emptyList(),
    val entryDate: LocalDate? = null,
    val entryId: Long = 0L,
    val body: String = "",
    val savedBody: String = "",
    val textRevisions: List<TextRevision> = emptyList(),
    val draftRestored: Boolean = false,
    val questions: String = "",
    val editingTemplate: Boolean = false,
    val busy: Boolean = false,
    val failed: Boolean = false,
) {
    val hasChanges: Boolean get() = body != savedBody
}

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journalRepository: JournalRepository,
    private val upsertJournalEntry: UpsertJournalEntryUseCase,
    private val editorDraftRepository: EditorDraftRepository,
    private val templates: JournalTemplateRepository,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {
    private val editor = MutableStateFlow(JournalEditorUiState())
    val uiState: StateFlow<JournalEditorUiState> = editor
    private var draftWrite: Job? = null

    fun onAction(action: JournalUserAction) {
        val state = editor.value
        if (state.busy) return
        when (action) {
            JournalUserAction.Show -> if (state.entryDate == null && !state.showArchive) show()
            JournalUserAction.Hide -> hide(state)
            JournalUserAction.OpenArchive -> if (!state.hasChanges) openArchive()
            is JournalUserAction.OpenDate -> if (state.showArchive) runOperation {
                openDate(action.date, editorDraftRepository.journalDraft.first())
            }
            is JournalUserAction.BodyChanged -> changeBody(action.body)
            JournalUserAction.UseTemplate -> if (JournalArchiveRules.canUseTemplate(state.entryId, state.body)) {
                changeBody(JournalArchiveRules.templateBody(state.questions))
            }
            JournalUserAction.EditTemplate -> editor.update { it.copy(editingTemplate = true, failed = false) }
            JournalUserAction.CloseTemplate -> editor.update { it.copy(editingTemplate = false, failed = false) }
            is JournalUserAction.SaveTemplate -> runOperation {
                templates.saveQuestions(action.questions)
                editor.update { it.copy(questions = action.questions, editingTemplate = false) }
            }
            JournalUserAction.Save -> save(state)
        }
    }

    private fun show() {
        editor.update { it.copy(visible = true) }
        runOperation {
            val draft = editorDraftRepository.journalDraft.first()
            openDate(draft?.entryDate ?: LocalDate.now(), draft)
        }
    }

    private suspend fun openDate(date: LocalDate, draft: JournalEditorDraft?) {
        val entry = journalRepository.getEntryForDate(date)
        val id = entry?.id ?: 0L
        val savedBody = entry?.body.orEmpty()
        val restored = draft?.takeIf {
            EditorDraftRules.matchesJournalEditor(it, id, date) &&
                EditorDraftRules.isMeaningfulJournalDraft(it.body, savedBody)
        }
        val questions = templates.getQuestions()
        editor.update {
            it.copy(
                showArchive = false,
                entries = emptyList(),
                entryDate = date,
                entryId = id,
                body = restored?.body ?: savedBody,
                savedBody = savedBody,
                textRevisions = entry?.textRevisions.orEmpty(),
                draftRestored = restored != null,
                questions = questions,
            )
        }
    }

    private fun openArchive() {
        editor.update { it.copy(showArchive = true) }
        runOperation {
            draftWrite?.join()
            val entries = journalRepository.getAllEntries()
            editor.update { it.copy(entries = entries) }
        }
    }

    private fun hide(state: JournalEditorUiState) = runOperation {
        if (state.hasChanges) {
            draftWrite?.join()
            editorDraftRepository.clearJournalDraft()
        }
        editor.value = JournalEditorUiState()
    }

    private fun changeBody(body: String) {
        val state = editor.value
        val date = state.entryDate ?: return
        editor.update { it.copy(body = body, failed = false) }
        val previousWrite = draftWrite
        draftWrite = viewModelScope.launch {
            previousWrite?.join()
            try {
                if (EditorDraftRules.isMeaningfulJournalDraft(body, state.savedBody)) {
                    editorDraftRepository.saveJournalDraft(
                        JournalEditorDraft(state.entryId, date, body, System.currentTimeMillis()),
                    )
                } else {
                    editorDraftRepository.clearJournalDraft()
                }
            } catch (_: IOException) {
                editor.update { it.copy(failed = true) }
            }
        }
    }

    private fun save(state: JournalEditorUiState) {
        val date = state.entryDate ?: return
        if (state.body.isBlank()) return
        runOperation {
            draftWrite?.join()
            checkNotNull(upsertJournalEntry(UpsertJournalEntryParams(entryDate = date, body = state.body)))
            try {
                editorDraftRepository.clearJournalDraft()
            } catch (_: IOException) {
                // A draft matching the saved entry is ignored when reopened.
            }
            editor.value = JournalEditorUiState()
            userMessageCenter.show(TaskUserMessage.JournalSaved)
        }
    }

    private fun runOperation(block: suspend () -> Unit) {
        editor.update { it.copy(busy = true, failed = false) }
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                editor.update { it.copy(failed = true) }
            } finally {
                editor.update { it.copy(busy = false) }
            }
        }
    }
}
