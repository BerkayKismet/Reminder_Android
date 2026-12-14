package com.example.lifeos.ui.settings

import com.example.lifeos.domain.sync.SyncConflictPreview
import com.example.lifeos.domain.sync.SyncConnectionView

/**
 * Ayarlar ekranı geçici durumu — sync pull çakışma önizlemesi, WebDAV hazırlığı ve S8 bağlantı sağlığı.
 */
data class SettingsUiState(
    val hasWebDavPassword: Boolean = false,
    val syncConflictPreview: SyncConflictPreview? = null,
    val syncConnection: SyncConnectionView? = null,
    val syncConnectionChecking: Boolean = false,
)
