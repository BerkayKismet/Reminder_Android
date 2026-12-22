package com.example.lifeos.ui

import com.example.lifeos.domain.StagedShareAttachment
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.TaskEditorDraft

import java.time.LocalDate
import java.time.LocalTime

data class QuickAddDraft(
    val text: String,
    val date: LocalDate,
    val notificationTime: LocalTime?,
    /** T4: chip ile başlığa geri alınan ipucu türleri. */
    val ignoredCueKinds: Set<String> = emptySet(),
)

/** T3: paylaşımla açılan düzenlenebilir taslak (metin + okunan ekler). */
data class ShareCaptureEditorDraft(
    val title: String,
    val description: String,
    val stagedAttachments: List<StagedShareAttachment> = emptyList(),
)

/** Görev editörünün açık/kapalı hali. Liste state'inden ayrı akar. */
data class TaskEditorState(
    val showTaskEditor: Boolean = false,
    val openedFromLifeReview: Boolean = false,
    val editingTask: Task? = null,
    val editorPreferredKind: LifeItemKind = LifeItemKind.TASK,
    val attachmentsForEditingTask: List<Attachment> = emptyList(),
    val quickAddDraft: QuickAddDraft? = null,
    /** Açılışta uygulanacak yerel taslak (S2). */
    val restoredDraft: TaskEditorDraft? = null,
    /** Android paylaşımından gelen taslak (T3). */
    val shareCaptureDraft: ShareCaptureEditorDraft? = null,
)
