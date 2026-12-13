package com.example.lifeos.ui

import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task

/** Görev editörünün açık/kapalı hali. Liste state'inden ayrı akar. */
data class TaskEditorState(
    val showTaskEditor: Boolean = false,
    val editingTask: Task? = null,
    val editorPreferredKind: LifeItemKind = LifeItemKind.TASK,
    val attachmentsForEditingTask: List<Attachment> = emptyList(),
)
