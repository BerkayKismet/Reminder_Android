package com.example.lifeos.ui.backup

import android.net.Uri
import com.example.lifeos.domain.backup.RecoveryConflictPolicy
import com.example.lifeos.domain.backup.RecoveryRecordKey

sealed interface BackupUserAction {
    data class ExportBackup(val uri: Uri) : BackupUserAction
    data class ExportEncryptedBackup(val uri: Uri, val passphrase: String) : BackupUserAction
    data class ExportIcsBackup(val uri: Uri) : BackupUserAction
    data class ImportIcsBackup(val uri: Uri) : BackupUserAction
    data object ConfirmIcsImport : BackupUserAction
    data class PrepareBackupRestore(val uri: Uri, val passphrase: String? = null) : BackupUserAction
    data object ConfirmBackupRestore : BackupUserAction
    data object CancelBackupRestore : BackupUserAction

    /** AG-C: denetlenen yedekten seçilen kayıtları mevcut verileri değiştirmeden ekler. */
    data object StartRecordRecovery : BackupUserAction
    data class ToggleRecoveryRecord(val key: RecoveryRecordKey) : BackupUserAction
    data object ReviewRecordRecovery : BackupUserAction
    data object EditRecoverySelection : BackupUserAction
    data class SetRecoveryPolicy(val policy: RecoveryConflictPolicy) : BackupUserAction
    data object ConfirmRecordRecovery : BackupUserAction

    /** S6: tarihli kopya klasörü (SAF DocumentTree). */
    data class SetVersionedBackupFolder(val uri: Uri) : BackupUserAction
    data object ClearVersionedBackupFolder : BackupUserAction
    data object RefreshVersionedBackups : BackupUserAction
    data class CreateVersionedBackup(val passphrase: String) : BackupUserAction
}
