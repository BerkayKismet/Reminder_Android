package com.example.lifeos.domain.backup

data class BackupRestorePreview(
    val exportedAtEpochMillis: Long?,
    val taskCount: Int,
    val otherRecordCount: Int,
    val attachmentCount: Int,
)

data class PreparedBackup(
    val preview: BackupRestorePreview,
    val snapshotJson: String,
)
