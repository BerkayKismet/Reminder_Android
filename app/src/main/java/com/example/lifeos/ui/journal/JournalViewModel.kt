package com.example.lifeos.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.EditorDraftRules
import com.example.lifeos.domain.model.JournalEditorDraft
import com.example.lifeos.domain.repository.EditorDraftRepository
import com.example.lifeos.domain.usecase.UpsertJournalEntryParams
import com.example.lifeos.domain.usecase.UpsertJournalEntryUseCase
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JournalEditorUiState(
    val showEditor: Boolean = false,
    val body: String = "",
    val entryId: Long = 0L,
    val entryDate: LocalDate = LocalDate.now(),
    val savedBody: String = "",
    val draftRestored: Boolean = false,
)

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val upsertJournalEntryUseCase: UpsertJournalEntryUseCase,
    private val editorDraftRepository: EditorDraftRepository,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    private val editor = MutableStateFlow(JournalEditorUiState())
    val uiState: StateFlow<JournalEditorUiState> = editor

    val showEditor: StateFlow<Boolean> = editor
        .map { it.showEditor }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun onAction(action: JournalUserAction) {
        when (action) {
            JournalUserAction.Show -> show()
            JournalUserAction.Hide -> hide()
            is JournalUserAction.BodyChanged -> onBodyChanged(action.body)
            is JournalUserAction.Prepare -> prepare(
                entryId = action.entryId,
                entryDate = action.entryDate,
                savedBody = action.savedBody,
            )
            is JournalUserAction.Upsert -> upsert(action)
        }
    }

    private fun prepare(entryId: Long, entryDate: LocalDate, savedBody: String) {
        viewModelScope.launch {
            val draft = editorDraftRepository.journalDraft.first()
            val useDraft = draft != null &&
                EditorDraftRules.matchesJournalEditor(draft, entryId, entryDate) &&
                EditorDraftRules.isMeaningfulJournalDraft(draft.body, savedBody)
            editor.value = JournalEditorUiState(
                showEditor = editor.value.showEditor,
                body = if (useDraft) draft.body else savedBody,
                entryId = entryId,
                entryDate = entryDate,
                savedBody = savedBody,
                draftRestored = useDraft,
            )
        }
    }

    private fun show() {
        viewModelScope.launch {
            val current = editor.value
            val draft = editorDraftRepository.journalDraft.first()
            if (draft != null &&
                EditorDraftRules.isMeaningfulJournalDraft(draft.body, current.savedBody) &&
                (draft.entryDate == current.entryDate || current.body.isEmpty())
            ) {
                editor.value = current.copy(
                    showEditor = true,
                    body = draft.body,
                    entryId = if (draft.entryId != 0L) draft.entryId else current.entryId,
                    entryDate = draft.entryDate,
                    draftRestored = true,
                )
            } else {
                editor.update { it.copy(showEditor = true) }
            }
        }
    }

    private fun hide() {
        viewModelScope.launch {
            // Vazgeç: taslağı sil, Room kaydına yazma.
            editorDraftRepository.clearJournalDraft()
            editor.update {
                it.copy(
                    showEditor = false,
                    body = it.savedBody,
                    draftRestored = false,
                )
            }
        }
    }

    private fun onBodyChanged(body: String) {
        editor.update { it.copy(body = body) }
        viewModelScope.launch {
            val state = editor.value.copy(body = body)
            if (!EditorDraftRules.isMeaningfulJournalDraft(state.body, state.savedBody)) {
                editorDraftRepository.clearJournalDraft()
                return@launch
            }
            editorDraftRepository.saveJournalDraft(
                JournalEditorDraft(
                    entryId = state.entryId,
                    entryDate = state.entryDate,
                    body = state.body,
                    updatedAtEpochMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    private fun upsert(action: JournalUserAction.Upsert) {
        viewModelScope.launch {
            runCatching {
                upsertJournalEntryUseCase(
                    UpsertJournalEntryParams(
                        id = action.id,
                        entryDate = action.entryDate,
                        body = action.body,
                    ),
                )
            }.onSuccess { entry ->
                editorDraftRepository.clearJournalDraft()
                editor.update {
                    it.copy(
                        showEditor = false,
                        body = entry?.body.orEmpty(),
                        savedBody = entry?.body.orEmpty(),
                        entryId = entry?.id ?: 0L,
                        draftRestored = false,
                    )
                }
                userMessageCenter.show(
                    if (entry != null) TaskUserMessage.JournalSaved
                    else TaskUserMessage.JournalSaveFailed,
                )
            }.onFailure {
                // Form açık kalır; taslağı yeniden yaz ki alanlar kaybolmasın (S3).
                val state = editor.value
                if (EditorDraftRules.isMeaningfulJournalDraft(state.body, state.savedBody)) {
                    runCatching {
                        editorDraftRepository.saveJournalDraft(
                            JournalEditorDraft(
                                entryId = state.entryId,
                                entryDate = state.entryDate,
                                body = state.body,
                                updatedAtEpochMillis = System.currentTimeMillis(),
                            ),
                        )
                    }
                }
                userMessageCenter.show(TaskUserMessage.JournalSaveFailed)
            }
        }
    }
}
