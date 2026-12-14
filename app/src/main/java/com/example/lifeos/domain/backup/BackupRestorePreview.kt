package com.example.lifeos.domain.backup

data class BackupRestorePreview(
    val exportedAtEpochMillis: Long?,
    val version: Int,
    val taskCount: Int,
    val otherRecordCount: Int,
    val attachmentCount: Int,
    val attachmentsWithContent: Int = 0,
    val attachmentsMissingContent: Int = 0,
    val attachmentsCorruptContent: Int = 0,
) {
    val hasAttachmentIntegrityIssues: Boolean
        get() = attachmentsMissingContent > 0 || attachmentsCorruptContent > 0
}

data class PreparedBackup(
    val preview: BackupRestorePreview,
    val snapshotJson: String,
)
