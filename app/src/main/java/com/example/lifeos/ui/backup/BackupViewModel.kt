package com.example.lifeos.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.backup.BackupRestorePreview
import com.example.lifeos.domain.backup.PreparedBackup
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class BackupImportUiState(
    val encryptedUri: String? = null,
    val wrongPassphrase: Boolean = false,
    val preview: BackupRestorePreview? = null,
    val busy: Boolean = false,
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository,
    private val categoryRepository: CategoryRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val sessionRefresh: SessionRefresh,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    private val importState = MutableStateFlow(BackupImportUiState())
    val importUiState: StateFlow<BackupImportUiState> = importState.asStateFlow()
    private var preparedBackup: PreparedBackup? = null
    private var previewJob: Job? = null
    private var restoring = false

    fun onAction(action: BackupUserAction) {
        when (action) {
            is BackupUserAction.ExportBackup -> exportBackup(action.uri)
            is BackupUserAction.ExportEncryptedBackup ->
                exportEncryptedBackup(action.uri, action.passphrase)
            is BackupUserAction.ExportIcsBackup -> exportIcsBackup(action.uri)
            is BackupUserAction.ImportIcsBackup -> importIcsBackup(action.uri)
            is BackupUserAction.PrepareBackupRestore -> prepareRestore(action.uri, action.passphrase)
            BackupUserAction.ConfirmBackupRestore -> confirmRestore()
            BackupUserAction.CancelBackupRestore -> cancelPreview()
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

    private fun prepareRestore(uri: Uri, passphrase: String?) {
        if (importState.value.busy) return
        val uriString = uri.toString()
        preparedBackup = null
        importState.value = BackupImportUiState(
            encryptedUri = uriString.takeIf { passphrase != null },
            busy = true,
        )
        previewJob = viewModelScope.launch {
            try {
                val prepared = backupRepository.prepareRestore(uriString, passphrase?.toCharArray())
                preparedBackup = prepared
                importState.value = BackupImportUiState(preview = prepared.preview)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: BackupPassphraseRequiredException) {
                importState.value = BackupImportUiState(encryptedUri = uriString)
            } catch (_: BackupWrongPassphraseException) {
                importState.value = BackupImportUiState(encryptedUri = uriString, wrongPassphrase = true)
            } catch (_: Exception) {
                importState.value = BackupImportUiState()
                show(TaskUserMessage.BackupFailed)
            }
        }
    }

    private fun confirmRestore() {
        val prepared = preparedBackup ?: return
        preparedBackup = null
        restoring = true
        importState.value = BackupImportUiState(busy = true)
        launch {
            try {
                val count = backupRepository.restoreSnapshotJson(prepared.snapshotJson)
                sessionRefresh.request(SessionRefreshKind.TASKS)
                show(TaskUserMessage.BackupImportSuccess(count))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                show(TaskUserMessage.BackupFailed)
            } finally {
                restoring = false
                importState.value = BackupImportUiState()
            }
        }
    }

    private fun cancelPreview() {
        if (restoring) return
        previewJob?.cancel()
        preparedBackup = null
        importState.value = BackupImportUiState()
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
