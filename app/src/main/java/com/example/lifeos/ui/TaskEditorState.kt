package com.example.lifeos.ui

import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task

import java.time.LocalDate
import java.time.LocalTime

data class QuickAddDraft(val text: String, val date: LocalDate, val notificationTime: LocalTime?)

/** Görev editörünün açık/kapalı hali. Liste state'inden ayrı akar. */
data class TaskEditorState(
    val showTaskEditor: Boolean = false,
    val editingTask: Task? = null,
    val editorPreferredKind: LifeItemKind = LifeItemKind.TASK,
    val attachmentsForEditingTask: List<Attachment> = emptyList(),
    val quickAddDraft: QuickAddDraft? = null,
)
