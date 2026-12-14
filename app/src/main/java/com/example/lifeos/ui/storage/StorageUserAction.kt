package com.example.lifeos.ui.storage

sealed interface StorageUserAction {
    data object Refresh : StorageUserAction
    data object RequestCleanupPreview : StorageUserAction
    data object ConfirmCleanup : StorageUserAction
    data object CancelCleanupPreview : StorageUserAction
}
