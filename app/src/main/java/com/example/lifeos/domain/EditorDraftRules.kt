package com.example.lifeos.domain

import com.example.lifeos.domain.model.JournalEditorDraft
import com.example.lifeos.domain.model.TaskEditorDraft

/** Yerel taslak anlamlı mı / hangi kayıtla eşleşir (S2). */
object EditorDraftRules {
    fun isMeaningfulTaskDraft(draft: TaskEditorDraft): Boolean =
        draft.title.isNotBlank() || draft.description.isNotBlank() || draft.subtasks.isNotEmpty()

    fun matchesTaskEditor(draft: TaskEditorDraft, editingTaskId: Long?): Boolean =
        draft.editingTaskId == editingTaskId

    fun isMeaningfulJournalDraft(
        body: String,
        savedBody: String? = null,
    ): Boolean {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return false
        return trimmed != savedBody.orEmpty().trim()
    }

    fun matchesJournalEditor(
        draft: JournalEditorDraft,
        entryId: Long,
        entryDate: java.time.LocalDate,
    ): Boolean =
        (draft.entryId == entryId) && (draft.entryDate == entryDate)
}
