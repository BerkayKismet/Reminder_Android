package com.example.lifeos.ui.backup

import android.net.Uri

sealed interface BackupUserAction {
    data class ExportBackup(val uri: Uri) : BackupUserAction
    data class ExportEncryptedBackup(val uri: Uri, val passphrase: String) : BackupUserAction
    data class ExportIcsBackup(val uri: Uri) : BackupUserAction
    data class ImportIcsBackup(val uri: Uri) : BackupUserAction
    data class ImportBackup(val uri: Uri, val passphrase: String? = null) : BackupUserAction
    data object CancelEncryptedImport : BackupUserAction
}
