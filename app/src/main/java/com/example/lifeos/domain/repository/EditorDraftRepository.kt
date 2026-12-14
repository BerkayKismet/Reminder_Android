package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.JournalEditorDraft
import com.example.lifeos.domain.model.TaskEditorDraft
import kotlinx.coroutines.flow.Flow

interface EditorDraftRepository {
    val taskDraft: Flow<TaskEditorDraft?>
    val journalDraft: Flow<JournalEditorDraft?>

    suspend fun saveTaskDraft(draft: TaskEditorDraft)
    suspend fun clearTaskDraft()

    suspend fun saveJournalDraft(draft: JournalEditorDraft)
    suspend fun clearJournalDraft()
}
