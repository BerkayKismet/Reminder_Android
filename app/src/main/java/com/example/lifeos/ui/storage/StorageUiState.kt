package com.example.lifeos.ui.storage

import com.example.lifeos.domain.storage.StorageCleanupPreview
import com.example.lifeos.domain.storage.StorageInventory

data class StorageUiState(
    val inventory: StorageInventory = StorageInventory(emptyList()),
    val loading: Boolean = true,
    val cleanupBusy: Boolean = false,
    val cleanupPreview: StorageCleanupPreview? = null,
)
