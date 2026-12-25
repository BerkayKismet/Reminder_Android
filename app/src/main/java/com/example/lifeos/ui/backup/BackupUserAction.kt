package com.example.lifeos.ui.backup

import android.net.Uri

sealed interface BackupUserAction {
    data class ExportBackup(val uri: Uri) : BackupUserAction
    data class ExportEncryptedBackup(val uri: Uri, val passphrase: String) : BackupUserAction
    data class ExportIcsBackup(val uri: Uri) : BackupUserAction
    data class ImportIcsBackup(val uri: Uri) : BackupUserAction
    data object ConfirmIcsImport : BackupUserAction
    data class PrepareBackupRestore(val uri: Uri, val passphrase: String? = null) : BackupUserAction
    data object ConfirmBackupRestore : BackupUserAction
    data object CancelBackupRestore : BackupUserAction

    /** S6: tarihli kopya klasörü (SAF DocumentTree). */
    data class SetVersionedBackupFolder(val uri: Uri) : BackupUserAction
    data object ClearVersionedBackupFolder : BackupUserAction
    data object RefreshVersionedBackups : BackupUserAction
    data class CreateVersionedBackup(val passphrase: String) : BackupUserAction
}
