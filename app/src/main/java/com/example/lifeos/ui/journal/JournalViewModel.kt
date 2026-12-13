package com.example.lifeos.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.usecase.UpsertJournalEntryParams
import com.example.lifeos.domain.usecase.UpsertJournalEntryUseCase
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val upsertJournalEntryUseCase: UpsertJournalEntryUseCase,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    private val editorOpen = MutableStateFlow(false)
    val showEditor: StateFlow<Boolean> = editorOpen.asStateFlow()

    fun onAction(action: JournalUserAction) {
        when (action) {
            JournalUserAction.Show -> editorOpen.value = true
            JournalUserAction.Hide -> editorOpen.value = false
            is JournalUserAction.Upsert -> upsert(action)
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
                editorOpen.value = false
                userMessageCenter.show(
                    if (entry != null) TaskUserMessage.JournalSaved
                    else TaskUserMessage.JournalSaveFailed,
                )
            }.onFailure {
                userMessageCenter.show(TaskUserMessage.JournalSaveFailed)
            }
        }
    }
}
