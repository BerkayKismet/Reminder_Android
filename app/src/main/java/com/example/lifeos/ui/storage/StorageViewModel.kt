package com.example.lifeos.ui.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.usecase.InspectStorageUseCase
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class StorageViewModel @Inject constructor(
    private val inspectStorageUseCase: InspectStorageUseCase,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StorageUiState())
    val uiState: StateFlow<StorageUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun onAction(action: StorageUserAction) {
        when (action) {
            StorageUserAction.Refresh -> refresh()
            StorageUserAction.RequestCleanupPreview -> showCleanupPreview()
            StorageUserAction.ConfirmCleanup -> confirmCleanup()
            StorageUserAction.CancelCleanupPreview ->
                _uiState.update { it.copy(cleanupPreview = null) }
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, cleanupPreview = null) }
            val inventory = runCatching { inspectStorageUseCase.loadInventory() }
                .getOrElse {
                    userMessageCenter.show(TaskUserMessage.StorageInspectFailed)
                    _uiState.update { state -> state.copy(loading = false) }
                    return@launch
                }
            _uiState.update {
                it.copy(inventory = inventory, loading = false)
            }
        }
    }

    private fun showCleanupPreview() {
        val inventory = _uiState.value.inventory
        val preview = inspectStorageUseCase.previewCleanup(inventory)
        _uiState.update { it.copy(cleanupPreview = preview) }
    }

    private fun confirmCleanup() {
        val preview = _uiState.value.cleanupPreview ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(cleanupBusy = true) }
            val deleted = runCatching { inspectStorageUseCase.deleteOrphans(preview) }
                .getOrElse {
                    userMessageCenter.show(TaskUserMessage.StorageCleanupFailed)
                    _uiState.update { it.copy(cleanupBusy = false, cleanupPreview = null) }
                    return@launch
                }
            userMessageCenter.show(TaskUserMessage.StorageCleanupSuccess(deleted))
            val inventory = runCatching { inspectStorageUseCase.loadInventory() }
                .getOrDefault(_uiState.value.inventory)
            _uiState.update {
                it.copy(
                    inventory = inventory,
                    cleanupBusy = false,
                    cleanupPreview = null,
                    loading = false,
                )
            }
        }
    }
}
