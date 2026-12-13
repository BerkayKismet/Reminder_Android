package com.example.lifeos.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.backup.BackupPassphraseRequiredException
import com.example.lifeos.domain.backup.BackupWrongPassphraseException
import com.example.lifeos.domain.repository.BackupRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.ui.SessionRefresh
import com.example.lifeos.ui.SessionRefreshKind
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository,
    private val categoryRepository: CategoryRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val sessionRefresh: SessionRefresh,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    private val pendingImportUri = MutableStateFlow<String?>(null)
    val pendingEncryptedImportUri: StateFlow<String?> = pendingImportUri.asStateFlow()

    fun onAction(action: BackupUserAction) {
        when (action) {
            is BackupUserAction.ExportBackup -> exportBackup(action.uri)
            is BackupUserAction.ExportEncryptedBackup ->
                exportEncryptedBackup(action.uri, action.passphrase)
            is BackupUserAction.ExportIcsBackup -> exportIcsBackup(action.uri)
            is BackupUserAction.ImportIcsBackup -> importIcsBackup(action.uri)
            is BackupUserAction.ImportBackup -> importBackup(action.uri, action.passphrase)
            BackupUserAction.CancelEncryptedImport -> {
                pendingImportUri.value = null
            }
        }
    }

    private fun exportBackup(uri: Uri) {
        launch {
            runCatching {
                backupRepository.exportToUri(uri.toString())
            }.onSuccess {
                markBackupSucceeded()
                show(TaskUserMessage.BackupExportSuccess)
            }.onFailure {
                show(TaskUserMessage.BackupFailed)
            }
        }
    }

    private fun exportEncryptedBackup(uri: Uri, passphrase: String) {
        launch {
            runCatching {
                backupRepository.exportEncryptedToUri(
                    uriString = uri.toString(),
                    passphrase = passphrase.toCharArray(),
                )
            }.onSuccess {
                markBackupSucceeded()
                show(TaskUserMessage.BackupExportSuccess)
            }.onFailure {
                show(TaskUserMessage.BackupFailed)
            }
        }
    }

    private fun exportIcsBackup(uri: Uri) {
        launch {
            runCatching {
                backupRepository.exportIcsToUri(uri.toString())
            }.onSuccess {
                show(TaskUserMessage.IcsExportSuccess)
            }.onFailure {
                show(TaskUserMessage.BackupFailed)
            }
        }
    }

    private fun importIcsBackup(uri: Uri) {
        launch {
            runCatching {
                val preferences = userPreferencesRepository.preferencesFlow.first()
                val categories = categoryRepository.getAllCategoriesSync()
                val categoryId = preferences.defaultCategoryId
                    ?: categories.firstOrNull()?.id
                    ?: error("Kategori yok")
                backupRepository.importIcsFromUri(uri.toString(), categoryId)
            }.onSuccess { count ->
                sessionRefresh.request(SessionRefreshKind.TASKS)
                show(TaskUserMessage.IcsImportSuccess(count))
            }.onFailure {
                show(TaskUserMessage.BackupFailed)
            }
        }
    }

    private fun importBackup(uri: Uri, passphrase: String?) {
        launch {
            runCatching {
                backupRepository.importFromUri(
                    uriString = uri.toString(),
                    passphrase = passphrase?.toCharArray(),
                )
            }.onSuccess { count ->
                pendingImportUri.value = null
                sessionRefresh.request(SessionRefreshKind.TASKS)
                show(TaskUserMessage.BackupImportSuccess(count))
            }.onFailure { error ->
                when (error) {
                    is BackupPassphraseRequiredException -> {
                        pendingImportUri.value = uri.toString()
                    }
                    is BackupWrongPassphraseException -> {
                        show(TaskUserMessage.BackupWrongPassphrase)
                    }
                    else -> show(TaskUserMessage.BackupFailed)
                }
            }
        }
    }

    private suspend fun markBackupSucceeded() {
        userPreferencesRepository.setLastBackupAtEpochMillis(System.currentTimeMillis())
    }

    private fun show(message: TaskUserMessage) {
        userMessageCenter.show(message)
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
