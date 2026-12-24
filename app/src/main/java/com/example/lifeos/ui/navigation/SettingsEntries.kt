package com.example.lifeos.ui.navigation

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.lifeos.ui.backup.BackupImportUiState
import com.example.lifeos.ui.backup.BackupUserAction
import com.example.lifeos.ui.backup.DeviceCheckViewModel
import com.example.lifeos.ui.backup.VersionedBackupUiState
import com.example.lifeos.ui.catalog.CatalogUiState
import com.example.lifeos.ui.screens.BackupScreen
import com.example.lifeos.ui.screens.DataSyncSection
import com.example.lifeos.ui.screens.DeviceCheckSection
import com.example.lifeos.ui.screens.MoreScreen
import com.example.lifeos.ui.screens.SettingsScreen
import com.example.lifeos.ui.screens.StorageScreen
import com.example.lifeos.ui.screens.TemplatesScreen
import com.example.lifeos.ui.screens.TrashScreen
import com.example.lifeos.ui.settings.SettingsUiState
import com.example.lifeos.ui.settings.SettingsUserAction
import com.example.lifeos.ui.storage.StorageViewModel
import com.example.lifeos.ui.TaskUiState
import com.example.lifeos.ui.templates.TemplatesViewModel
import com.example.lifeos.ui.trash.TrashViewModel

internal fun EntryProviderScope<NavKey>.settingsEntries(
    uiState: TaskUiState,
    catalog: CatalogUiState,
    navigator: Navigator,
    homeNavigation: HomeScreenNavigation,
    moreNavigation: MoreScreenNavigation,
    settingsUi: SettingsUiState,
    backupImport: BackupImportUiState,
    versionedBackup: VersionedBackupUiState,
    onSettingsAction: (SettingsUserAction) -> Unit,
    onBackupAction: (BackupUserAction) -> Unit,
) {
    entry<MoreRoute> {
        MoreScreen(
            navigation = moreNavigation,
            favorites = uiState.preferences.moreFavorites,
            onSaveFavorites = { onSettingsAction(SettingsUserAction.SetMoreFavorites(it)) },
            lastBackupAtEpochMillis = uiState.preferences.lastBackupAtEpochMillis,
        )
    }
    entry<SettingsRoute> {
        SettingsScreen(
            preferences = uiState.preferences,
            settingsUi = settingsUi,
            categories = catalog.categories,
            onBack = dropUnlessResumed { navigator.goBack() },
            onOpenBackup = homeNavigation.onOpenBackup,
            onOpenPlace = { key -> navigator.navigate(PlacesRoute(key)) },
            onAction = onSettingsAction,
        )
    }
    entry<TrashRoute> {
        val trashViewModel: TrashViewModel = hiltViewModel()
        val trashedTasks by trashViewModel.trashedTasks.collectAsStateWithLifecycle()
        TrashScreen(
            tasks = trashedTasks,
            onBack = dropUnlessResumed { navigator.goBack() },
            onRestore = trashViewModel::restore,
            onPurge = trashViewModel::purge,
        )
    }
    entry<TemplatesRoute> {
        val templatesViewModel: TemplatesViewModel = hiltViewModel()
        val templates by templatesViewModel.templates.collectAsStateWithLifecycle()
        TemplatesScreen(
            templates = templates,
            onBack = dropUnlessResumed { navigator.goBack() },
            onEdit = templatesViewModel::edit,
            onDuplicate = templatesViewModel::duplicate,
            onMoveUp = templatesViewModel::moveUp,
            onMoveDown = templatesViewModel::moveDown,
            onDelete = templatesViewModel::delete,
        )
    }
    entry<StorageRoute> {
        val storageViewModel: StorageViewModel = hiltViewModel()
        val storageState by storageViewModel.uiState.collectAsStateWithLifecycle()
        StorageScreen(
            state = storageState,
            onAction = storageViewModel::onAction,
            onBack = dropUnlessResumed { navigator.goBack() },
        )
    }
    entry<BackupRoute> {
        val deviceCheckViewModel: DeviceCheckViewModel = hiltViewModel()
        val deviceCheck by deviceCheckViewModel.uiState.collectAsStateWithLifecycle()
        BackupScreen(
            onBack = dropUnlessResumed {
                onBackupAction(BackupUserAction.CancelBackupRestore)
                onSettingsAction(SettingsUserAction.CancelSyncPullPreview)
                navigator.goBack()
            },
            onExport = { onBackupAction(BackupUserAction.ExportBackup(it)) },
            onExportEncrypted = { uri, passphrase ->
                onBackupAction(BackupUserAction.ExportEncryptedBackup(uri, passphrase))
            },
            onExportIcs = { onBackupAction(BackupUserAction.ExportIcsBackup(it)) },
            onImportIcs = { onBackupAction(BackupUserAction.ImportIcsBackup(it)) },
            onConfirmIcsImport = { onBackupAction(BackupUserAction.ConfirmIcsImport) },
            onImport = { uri, passphrase ->
                onBackupAction(BackupUserAction.PrepareBackupRestore(uri, passphrase))
            },
            importState = backupImport,
            versionedBackup = versionedBackup,
            onVersionedBackupAction = onBackupAction,
            onConfirmRestore = { onBackupAction(BackupUserAction.ConfirmBackupRestore) },
            onCancelRestore = { onBackupAction(BackupUserAction.CancelBackupRestore) },
            lastBackupAtEpochMillis = uiState.preferences.lastBackupAtEpochMillis,
            lastSyncAtEpochMillis = uiState.preferences.lastG1SyncAtEpochMillis,
            lastSyncErrorAtEpochMillis = uiState.preferences.lastSyncErrorAtEpochMillis,
            onOpenStorage = dropUnlessResumed { navigator.navigate(StorageRoute) },
            deviceCheckContent = {
                DeviceCheckSection(
                    state = deviceCheck,
                    onOpen = deviceCheckViewModel::open,
                    onRefresh = deviceCheckViewModel::refresh,
                    onClose = deviceCheckViewModel::close,
                    onVersionedFolderPicked = {
                        onBackupAction(BackupUserAction.SetVersionedBackupFolder(it))
                    },
                    onSyncFolderPicked = {
                        onSettingsAction(SettingsUserAction.SetSyncFolderUri(it.toString()))
                    },
                    onOpenAppSettings = dropUnlessResumed { navigator.navigate(SettingsRoute) },
                )
            },
            syncContent = {
                DataSyncSection(
                    preferences = uiState.preferences,
                    hasWebDavPassword = settingsUi.hasWebDavPassword,
                    syncConflictPreview = settingsUi.syncConflictPreview,
                    syncConnection = settingsUi.syncConnection,
                    syncConnectionChecking = settingsUi.syncConnectionChecking,
                    onAction = onSettingsAction,
                )
            },
        )
    }
}
