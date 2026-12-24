package com.example.lifeos.domain.backup

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.Notebook
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

enum class RecoveryRecordKind { PROJECT, ITEM, PERSON, ASSET }

data class RecoveryRecordKey(val kind: RecoveryRecordKind, val id: Long)

/** Yedekte seçilebilen kayıt. Tekrarlayan seri tek satırdır. */
data class RecoverableRecord(
    val key: RecoveryRecordKey,
    val title: String,
    val itemKind: LifeItemKind? = null,
    val date: LocalDate? = null,
    val isPrivate: Boolean = false,
)

enum class RecoveryConflictPolicy { CREATE_COPY, KEEP_EXISTING }

data class RecoveryConflict(
    val key: RecoveryRecordKey,
    val backupTitle: String,
    val existingTitle: String,
    val existingInTrash: Boolean = false,
    val isPrivate: Boolean = false,
)

data class RecoveryOutcome(
    val recordCount: Int,
    val attachmentCount: Int,
    val missingAttachmentCount: Int,
)

data class RecoveryPreview(
    val selection: Set<RecoveryRecordKey>,
    val conflicts: List<RecoveryConflict>,
    val copyOutcome: RecoveryOutcome,
    val keepOutcome: RecoveryOutcome,
) {
    fun outcome(policy: RecoveryConflictPolicy): RecoveryOutcome = when (policy) {
        RecoveryConflictPolicy.CREATE_COPY -> copyOutcome
        RecoveryConflictPolicy.KEEP_EXISTING -> keepOutcome
    }
}

sealed interface RecoveryResult {
    data class Applied(val outcome: RecoveryOutcome) : RecoveryResult

    /** Kayıtlar önizlemeden sonra değişti, hiçbir şey yazılmadı. */
    data class ReviewAgain(val preview: RecoveryPreview) : RecoveryResult
}

data class RecoveryAttachment(val attachment: Attachment, val hasContent: Boolean)

/** Kurtarmanın karşılaştırdığı kayıtlar; yedek ve cihaz için aynı biçim kullanılır. */
data class RecoveryData(
    val categories: List<Category> = emptyList(),
    val notebooks: List<Notebook> = emptyList(),
    val people: List<Person> = emptyList(),
    val assets: List<Asset> = emptyList(),
    val projects: List<Project> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val habitLogs: List<HabitCompletion> = emptyList(),
    val noteLinks: List<NoteLink> = emptyList(),
    val attachments: List<RecoveryAttachment> = emptyList(),
)

/** [sourceIndex], içeriğin [RecoveryData.attachments] içindeki yeridir. */
data class PlannedAttachment(val sourceIndex: Int, val attachment: Attachment)

/** Yalnızca eklenecek kayıtlar. Cihazdaki hiçbir kaydı değiştirmez. */
data class RecoveryPlan(
    val categories: List<Category>,
    val notebooks: List<Notebook>,
    val people: List<Person>,
    val assets: List<Asset>,
    val projects: List<Project>,
    val tasks: List<Task>,
    val habitLogs: List<HabitCompletion>,
    val noteLinks: List<NoteLink>,
    val attachments: List<PlannedAttachment>,
    val outcome: RecoveryOutcome,
)
