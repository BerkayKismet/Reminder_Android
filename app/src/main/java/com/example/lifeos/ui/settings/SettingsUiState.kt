package com.example.lifeos.ui.settings

import com.example.lifeos.domain.sync.SyncConflictPreview

/**
 * Ayarlar ekranı geçici durumu — sync pull çakışma önizlemesi ve WebDAV hazırlığı.
 */
data class SettingsUiState(
    val hasWebDavPassword: Boolean = false,
    val syncConflictPreview: SyncConflictPreview? = null,
)
