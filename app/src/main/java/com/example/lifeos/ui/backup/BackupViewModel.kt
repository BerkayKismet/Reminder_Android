package com.example.lifeos.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.backup.BackupRestorePreview
import com.example.lifeos.domain.backup.IcsImportPreview
import com.example.lifeos.domain.backup.IcsImportResult
import com.example.lifeos.domain.backup.PreparedBackup
import com.example.lifeos.domain.backup.BackupPassphraseRequiredException
import com.example.lifeos.domain.backup.BackupWrongPassphraseException
import com.example.lifeos.domain.backup.VersionedBackupCopy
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupImportUiState(
    val encryptedUri: String? = null,
    val wrongPassphrase: Boolean = false,
    val preview: BackupRestorePreview? = null,
    val icsPreview: IcsImportPreview? = null,
    val icsPreviewChanged: Boolean = false,
    val busy: Boolean = false,
)

data class VersionedBackupUiState(
    val folderUri: String? = null,
    val copies: List<VersionedBackupCopy> = emptyList(),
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

    private val versionedState = MutableStateFlow(VersionedBackupUiState())
    val versionedUiState: StateFlow<VersionedBackupUiState> = versionedState.asStateFlow()

    private var preparedBackup: PreparedBackup? = null
    private var previewJob: Job? = null
    private var restoring = false

    init {
        viewModelScope.launch {
            userPreferencesRepository.preferencesFlow
                .map { it.versionedBackupFolderUri }
                .distinctUntilChanged()
                .collect { folderUri ->
                    versionedState.update { it.copy(folderUri = folderUri) }
                    if (folderUri.isNullOrBlank()) {
                        versionedState.update { it.copy(copies = emptyList(), busy = false) }
                    } else {
                        refreshVersionedBackups(folderUri)
                    }
                }
        }
    }

    fun onAction(action: BackupUserAction) {
        when (action) {
            is BackupUserAction.ExportBackup -> exportBackup(action.uri)
            is BackupUserAction.ExportEncryptedBackup ->
                exportEncryptedBackup(action.uri, action.passphrase)
            is BackupUserAction.ExportIcsBackup -> exportIcsBackup(action.uri)
            is BackupUserAction.ImportIcsBackup -> prepareIcsImport(action.uri)
            BackupUserAction.ConfirmIcsImport -> confirmIcsImport()
            is BackupUserAction.PrepareBackupRestore -> prepareRestore(action.uri, action.passphrase)
            BackupUserAction.ConfirmBackupRestore -> confirmRestore()
            BackupUserAction.CancelBackupRestore -> cancelPreview()
            is BackupUserAction.SetVersionedBackupFolder -> setVersionedFolder(action.uri)
            BackupUserAction.ClearVersionedBackupFolder -> clearVersionedFolder()
            BackupUserAction.RefreshVersionedBackups -> {
                val folder = versionedState.value.folderUri ?: return
                launch { refreshVersionedBackups(folder) }
            }
            is BackupUserAction.CreateVersionedBackup -> createVersionedBackup(action.passphrase)
        }
    }

    private fun setVersionedFolder(uri: Uri) {
        launch {
            val uriString = uri.toString()
            runCatching {
                backupRepository.takeVersionedBackupFolderPermission(uriString)
                userPreferencesRepository.setVersionedBackupFolderUri(uriString)
            }.onFailure {
                show(TaskUserMessage.BackupFailed)
            }
        }
    }

    private fun clearVersionedFolder() {
        launch {
            userPreferencesRepository.setVersionedBackupFolderUri(null)
        }
    }

    private suspend fun refreshVersionedBackups(folderUri: String) {
        versionedState.update { it.copy(busy = true) }
        runCatching {
            backupRepository.listVersionedBackups(folderUri)
        }.onSuccess { copies ->
            versionedState.update { it.copy(copies = copies, busy = false) }
        }.onFailure {
            versionedState.update { it.copy(busy = false) }
            show(TaskUserMessage.BackupFailed)
        }
    }

    private fun createVersionedBackup(passphrase: String) {
        val folder = versionedState.value.folderUri ?: return
        if (versionedState.value.busy) return
        launch {
            versionedState.update { it.copy(busy = true) }
            runCatching {
                backupRepository.exportVerifiedVersionedEncrypted(
                    folderUriString = folder,
                    passphrase = passphrase.toCharArray(),
                )
            }.onSuccess {
                markBackupSucceeded()
                refreshVersionedBackups(folder)
                show(TaskUserMessage.BackupExportSuccess)
            }.onFailure {
                versionedState.update { it.copy(busy = false) }
                // Önceki kopyalar korunur; kullanıcıya başarısızlığı bildir.
                show(TaskUserMessage.BackupFailed)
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

    private fun prepareIcsImport(uri: Uri) {
        if (importState.value.busy) return
        preparedBackup = null
        importState.value = BackupImportUiState(busy = true)
        previewJob = viewModelScope.launch {
            try {
                val preview = backupRepository.prepareIcsImport(uri.toString())
                importState.value = BackupImportUiState(icsPreview = preview)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                importState.value = BackupImportUiState()
                show(TaskUserMessage.BackupFailed)
            }
        }
    }

    private fun confirmIcsImport() {
        val previousState = importState.value
        val preview = previousState.icsPreview ?: return
        restoring = true
        importState.value = BackupImportUiState(busy = true)
        launch {
            try {
                val preferredId = userPreferencesRepository.preferencesFlow.first().defaultCategoryId
                val categories = categoryRepository.getAllCategoriesSync()
                val categoryId = categories.firstOrNull { it.id == preferredId }?.id
                    ?: categories.firstOrNull()?.id
                    ?: error("Kategori yok")
                when (val result = backupRepository.confirmIcsImport(preview, categoryId)) {
                    is IcsImportResult.Applied -> {
                        importState.value = BackupImportUiState()
                        sessionRefresh.request(SessionRefreshKind.TASKS)
                        show(TaskUserMessage.IcsImportSuccess(result.tasks.size))
                    }
                    is IcsImportResult.ReviewAgain -> {
                        importState.value = BackupImportUiState(
                            icsPreview = result.preview,
                            icsPreviewChanged = true,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                importState.value = previousState
                show(TaskUserMessage.BackupFailed)
            } finally {
                restoring = false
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
