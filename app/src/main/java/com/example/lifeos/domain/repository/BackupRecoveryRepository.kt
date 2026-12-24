package com.example.lifeos.domain.repository

import com.example.lifeos.domain.backup.RecoverableRecord
import com.example.lifeos.domain.backup.RecoveryConflictPolicy
import com.example.lifeos.domain.backup.RecoveryPreview
import com.example.lifeos.domain.backup.RecoveryRecordKey
import com.example.lifeos.domain.backup.RecoveryResult

/** Doğrulanmış yedek gövdesinden seçilen kayıtları mevcut verileri değiştirmeden ekler. */
interface BackupRecoveryRepository {
    suspend fun listRecords(snapshotJson: String): List<RecoverableRecord>

    suspend fun previewRecovery(snapshotJson: String, selection: Set<RecoveryRecordKey>): RecoveryPreview

    suspend fun recover(
        snapshotJson: String,
        preview: RecoveryPreview,
        policy: RecoveryConflictPolicy,
    ): RecoveryResult
}
