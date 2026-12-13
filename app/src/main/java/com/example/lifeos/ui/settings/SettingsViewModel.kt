package com.example.lifeos.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.data.sync.G1AutoSyncScheduler
import com.example.lifeos.data.sync.SyncSecretsStore
import com.example.lifeos.data.sync.UserOwnedStorageSyncTransport
import com.example.lifeos.domain.BackupFreshness
import com.example.lifeos.domain.backup.BackupEnvelope
import com.example.lifeos.domain.backup.BackupFormats
import com.example.lifeos.domain.backup.BackupWrongPassphraseException
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.repository.BackupRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.SyncPullResult
import com.example.lifeos.domain.sync.SyncResult
import com.example.lifeos.domain.sync.SyncSnapshot
import com.example.lifeos.domain.sync.SyncTransport
import com.example.lifeos.domain.usecase.BuildSyncConflictPreviewUseCase
import com.example.lifeos.domain.usecase.CalendarSyncResult
import com.example.lifeos.domain.usecase.SyncDeviceCalendarUseCase
import com.example.lifeos.notification.DailyDigestScheduler
import com.example.lifeos.ui.SessionRefresh
import com.example.lifeos.ui.SessionRefreshKind
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import com.example.lifeos.ui.location.ContextReminderSync
import com.example.lifeos.ui.location.PlaceCoordinateSaver
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val backupRepository: BackupRepository,
    private val syncTransport: SyncTransport,
    private val userOwnedStorageSyncTransport: UserOwnedStorageSyncTransport,
    private val syncSecretsStore: SyncSecretsStore,
    private val autoSyncScheduler: G1AutoSyncScheduler,
    private val dailyDigestScheduler: DailyDigestScheduler,
    private val syncDeviceCalendarUseCase: SyncDeviceCalendarUseCase,
    private val buildSyncConflictPreviewUseCase: BuildSyncConflictPreviewUseCase,
    private val contextReminderSync: ContextReminderSync,
    private val placeCoordinateSaver: PlaceCoordinateSaver,
    private val sessionRefresh: SessionRefresh,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    val userMessage: StateFlow<TaskUserMessage?> = userMessageCenter.message

    private val _uiState = MutableStateFlow(
        SettingsUiState(hasWebDavPassword = syncSecretsStore.hasWebDavPassword()),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var pendingPullPlainJson: String? = null

    fun onMessageShown() {
        userMessageCenter.consume()
    }

    fun onAction(action: SettingsUserAction) {
        when (action) {
            is SettingsUserAction.SetThemeMode ->
                launch { userPreferencesRepository.setThemeMode(action.mode) }
            is SettingsUserAction.SetUseDynamicColor ->
                launch { userPreferencesRepository.setUseDynamicColor(action.enabled) }
            is SettingsUserAction.SetDefaultNotificationTime ->
                launch { userPreferencesRepository.setDefaultNotificationTime(action.time) }
            is SettingsUserAction.SetDefaultRemindBeforeMinutes ->
                launch { userPreferencesRepository.setDefaultRemindBeforeMinutes(action.minutes) }
            is SettingsUserAction.SetDefaultCategoryId ->
                launch { userPreferencesRepository.setDefaultCategoryId(action.categoryId) }
            is SettingsUserAction.SetSnoozeMinutes ->
                launch { userPreferencesRepository.setSnoozeMinutes(action.minutes) }
            is SettingsUserAction.SetAppLockEnabled ->
                launch { userPreferencesRepository.setAppLockEnabled(action.enabled) }
            is SettingsUserAction.SetSyncOptInEnabled -> setSyncOptInEnabled(action.enabled)
            is SettingsUserAction.SetSyncCarrier -> setSyncCarrier(action.carrier)
            is SettingsUserAction.SetSyncFolderUri -> setSyncFolderUri(action.uri)
            is SettingsUserAction.SetWebDavUrl -> setWebDavUrl(action.url)
            is SettingsUserAction.SetWebDavUsername -> setWebDavUsername(action.username)
            is SettingsUserAction.SaveWebDavPassword -> saveWebDavPassword(action.password)
            SettingsUserAction.ClearWebDavPassword -> clearWebDavPassword()
            is SettingsUserAction.SetAutoSyncInterval -> setAutoSyncInterval(action.interval)
            is SettingsUserAction.SaveAutoSyncPassphrase ->
                saveAutoSyncPassphrase(action.passphrase)
            SettingsUserAction.ClearAutoSyncPassphrase -> clearAutoSyncPassphrase()
            is SettingsUserAction.SyncPushEncrypted -> syncPushEncrypted(action.passphrase)
            is SettingsUserAction.SyncPullEncrypted -> syncPullEncrypted(action.passphrase)
            SettingsUserAction.ConfirmSyncPull -> confirmSyncPull()
            SettingsUserAction.CancelSyncPullPreview -> cancelSyncPullPreview()
            is SettingsUserAction.SetQuietHoursEnabled ->
                launch { userPreferencesRepository.setQuietHoursEnabled(action.enabled) }
            is SettingsUserAction.SetQuietHoursStart ->
                launch { userPreferencesRepository.setQuietHoursStart(action.time) }
            is SettingsUserAction.SetQuietHoursEnd ->
                launch { userPreferencesRepository.setQuietHoursEnd(action.time) }
            is SettingsUserAction.SetDailyDigestEnabled -> setDailyDigestEnabled(action.enabled)
            is SettingsUserAction.SetDailyDigestTime -> setDailyDigestTime(action.time)
            is SettingsUserAction.SetLocationRemindersEnabled ->
                setLocationRemindersEnabled(action.enabled)
            is SettingsUserAction.SetAwayModeEnabled ->
                launch { userPreferencesRepository.setAwayModeEnabled(action.enabled) }
            is SettingsUserAction.SaveHomeLocation ->
                savePlace(SavedPlaceKeys.HOME, action.latitude, action.longitude)
            is SettingsUserAction.SaveWorkLocation ->
                savePlace(SavedPlaceKeys.WORK, action.latitude, action.longitude)
            SettingsUserAction.ClearHomeLocation ->
                launch { placeCoordinateSaver.clear(SavedPlaceKeys.HOME) }
            SettingsUserAction.ClearWorkLocation ->
                launch { placeCoordinateSaver.clear(SavedPlaceKeys.WORK) }
            is SettingsUserAction.SetCalendarSyncEnabled ->
                setCalendarSyncEnabled(action.enabled)
            is SettingsUserAction.SetCalendarConflictPolicy ->
                setCalendarConflictPolicy(action.policy)
            SettingsUserAction.SyncDeviceCalendarNow -> syncDeviceCalendarNow()
            is SettingsUserAction.SetHealthConnectEnabled ->
                setHealthConnectEnabled(action.enabled)
            is SettingsUserAction.SetOnboardingCompleted ->
                launch { userPreferencesRepository.setOnboardingCompleted(action.completed) }
            is SettingsUserAction.SetSimpleMode ->
                launch { userPreferencesRepository.setSimpleMode(action.enabled) }
            is SettingsUserAction.SetTodayUrgentOnly ->
                launch { userPreferencesRepository.setTodayUrgentOnly(action.enabled) }
            is SettingsUserAction.SetAdvancedLifeToolsEnabled ->
                launch { userPreferencesRepository.setAdvancedLifeToolsEnabled(action.enabled) }
            is SettingsUserAction.MuteBackupReminder ->
                launch {
                    userPreferencesRepository.setBackupReminderMutedUntilEpochMillis(
                        BackupFreshness.muteUntil(action.days),
                    )
                }
            is SettingsUserAction.DismissEveningWindDown ->
                launch {
                    userPreferencesRepository.setEveningWindDownDismissedEpochDay(
                        action.epochDay,
                    )
                }
        }
    }

    private fun setSyncOptInEnabled(enabled: Boolean) {
        launch {
            userPreferencesRepository.setSyncOptInEnabled(enabled)
            rescheduleAutoSync()
        }
    }

    private fun setSyncCarrier(carrier: SyncCarrier) {
        launch {
            userPreferencesRepository.setSyncCarrier(carrier)
            rescheduleAutoSync()
        }
    }

    private fun setSyncFolderUri(uri: String?) {
        launch {
            if (uri != null) {
                runCatching { userOwnedStorageSyncTransport.takePersistablePermission(uri) }
            }
            userPreferencesRepository.setSyncFolderUri(uri)
            rescheduleAutoSync()
        }
    }

    private fun setWebDavUrl(url: String?) {
        launch {
            userPreferencesRepository.setWebDavUrl(url?.trim()?.takeIf { it.isNotEmpty() })
            rescheduleAutoSync()
        }
    }

    private fun setWebDavUsername(username: String?) {
        launch {
            userPreferencesRepository.setWebDavUsername(
                username?.trim()?.takeIf { it.isNotEmpty() },
            )
            rescheduleAutoSync()
        }
    }

    private fun saveWebDavPassword(password: String) {
        launch {
            val secret = password.toCharArray()
            try {
                syncSecretsStore.saveWebDavPassword(secret)
            } finally {
                secret.fill('\u0000')
            }
            _uiState.update { it.copy(hasWebDavPassword = true) }
            rescheduleAutoSync()
            showUserMessage(TaskUserMessage.WebDavPasswordSaved)
        }
    }

    private fun clearWebDavPassword() {
        launch {
            syncSecretsStore.clearWebDavPassword()
            _uiState.update { it.copy(hasWebDavPassword = false) }
            rescheduleAutoSync()
            showUserMessage(TaskUserMessage.WebDavPasswordCleared)
        }
    }

    private fun setAutoSyncInterval(interval: AutoSyncInterval) {
        launch {
            userPreferencesRepository.setAutoSyncInterval(interval)
            rescheduleAutoSync()
        }
    }

    private fun saveAutoSyncPassphrase(passphrase: String) {
        launch {
            val secret = passphrase.toCharArray()
            try {
                syncSecretsStore.savePassphrase(secret)
            } finally {
                secret.fill('\u0000')
            }
            rescheduleAutoSync()
            showUserMessage(TaskUserMessage.AutoSyncPassphraseSaved)
        }
    }

    private fun clearAutoSyncPassphrase() {
        launch {
            syncSecretsStore.clearPassphrase()
            rescheduleAutoSync()
            showUserMessage(TaskUserMessage.AutoSyncPassphraseCleared)
        }
    }

    private suspend fun rescheduleAutoSync() {
        val prefs = userPreferencesRepository.preferencesFlow.first()
        autoSyncScheduler.sync(prefs, syncSecretsStore.hasPassphrase())
    }

    private fun syncPushEncrypted(passphrase: String) {
        launch {
            runCatching {
                val plain = backupRepository.createSnapshotJson()
                val secret = passphrase.toCharArray()
                val encrypted = try {
                    BackupEnvelope.encryptDocument(plain, secret)
                } finally {
                    secret.fill('\u0000')
                }
                val result = syncTransport.push(
                    SyncSnapshot(
                        payloadUtf8 = encrypted,
                        contentVersion = BackupFormats.VERSION,
                        createdAtEpochMs = System.currentTimeMillis(),
                    ),
                )
                when (result) {
                    SyncResult.Success -> {
                        userPreferencesRepository.setLastG1SyncAtEpochMillis(
                            System.currentTimeMillis(),
                        )
                        showUserMessage(TaskUserMessage.SyncPushSuccess)
                    }
                    SyncResult.Skipped -> showUserMessage(TaskUserMessage.SyncSkipped)
                    is SyncResult.Failed -> showUserMessage(TaskUserMessage.SyncFailed)
                }
            }.onFailure {
                showUserMessage(TaskUserMessage.SyncFailed)
            }
        }
    }

    private fun syncPullEncrypted(passphrase: String) {
        launch {
            runCatching {
                when (val pull = syncTransport.pull()) {
                    SyncPullResult.Skipped -> {
                        showUserMessage(TaskUserMessage.SyncSkipped)
                        return@runCatching
                    }
                    SyncPullResult.Empty -> {
                        showUserMessage(TaskUserMessage.SyncEmpty)
                        return@runCatching
                    }
                    is SyncPullResult.Failed -> {
                        showUserMessage(TaskUserMessage.SyncFailed)
                        return@runCatching
                    }
                    is SyncPullResult.Available -> {
                        val secret = passphrase.toCharArray()
                        val plain = try {
                            BackupEnvelope.decryptDocument(pull.snapshot.payloadUtf8, secret)
                        } finally {
                            secret.fill('\u0000')
                        }
                        val preview = buildSyncConflictPreviewUseCase(
                            remote = pull.snapshot,
                            plainJson = plain,
                        )
                        pendingPullPlainJson = plain
                        _uiState.update { it.copy(syncConflictPreview = preview) }
                    }
                }
            }.onFailure { error ->
                when (error) {
                    is BackupWrongPassphraseException ->
                        showUserMessage(TaskUserMessage.BackupWrongPassphrase)
                    else -> showUserMessage(TaskUserMessage.SyncFailed)
                }
            }
        }
    }

    private fun confirmSyncPull() {
        launch {
            val plain = pendingPullPlainJson
            if (plain == null) {
                cancelSyncPullPreview()
                return@launch
            }
            runCatching {
                val count = backupRepository.restoreSnapshotJson(plain)
                userPreferencesRepository.setLastG1SyncAtEpochMillis(System.currentTimeMillis())
                sessionRefresh.request(SessionRefreshKind.TASKS)
                showUserMessage(TaskUserMessage.BackupImportSuccess(count))
            }.onFailure { error ->
                when (error) {
                    is BackupWrongPassphraseException ->
                        showUserMessage(TaskUserMessage.BackupWrongPassphrase)
                    else -> showUserMessage(TaskUserMessage.SyncFailed)
                }
            }
            pendingPullPlainJson = null
            _uiState.update { it.copy(syncConflictPreview = null) }
        }
    }

    private fun cancelSyncPullPreview() {
        pendingPullPlainJson = null
        _uiState.update { it.copy(syncConflictPreview = null) }
    }

    private fun setDailyDigestEnabled(enabled: Boolean) {
        launch {
            userPreferencesRepository.setDailyDigestEnabled(enabled)
            dailyDigestScheduler.sync(userPreferencesRepository.preferencesFlow.first())
        }
    }

    private fun setDailyDigestTime(time: LocalTime) {
        launch {
            userPreferencesRepository.setDailyDigestTime(time)
            dailyDigestScheduler.sync(userPreferencesRepository.preferencesFlow.first())
        }
    }

    private fun setLocationRemindersEnabled(enabled: Boolean) {
        launch {
            userPreferencesRepository.setLocationRemindersEnabled(enabled)
            contextReminderSync.sync()
        }
    }

    private fun setCalendarSyncEnabled(enabled: Boolean) {
        launch {
            userPreferencesRepository.setCalendarSyncEnabled(enabled)
            if (enabled) {
                syncDeviceCalendar()
            }
        }
    }

    private fun setCalendarConflictPolicy(policy: CalendarConflictPolicy) {
        launch {
            userPreferencesRepository.setCalendarConflictPolicy(policy)
        }
    }

    private fun syncDeviceCalendarNow() {
        launch { syncDeviceCalendar() }
    }

    private suspend fun syncDeviceCalendar() {
        runCatching {
            syncDeviceCalendarUseCase()
        }.onSuccess { result ->
            when (result) {
                CalendarSyncResult.Disabled ->
                    showUserMessage(TaskUserMessage.CalendarSyncDisabled)
                CalendarSyncResult.PermissionRequired ->
                    showUserMessage(TaskUserMessage.CalendarPermissionNeeded)
                CalendarSyncResult.NoCalendar ->
                    showUserMessage(TaskUserMessage.CalendarSyncNoCalendar)
                is CalendarSyncResult.Success -> {
                    sessionRefresh.request(SessionRefreshKind.TASKS)
                    showUserMessage(
                        TaskUserMessage.CalendarSyncSuccess(
                            pushed = result.pushed,
                            pulled = result.pulled,
                            updated = result.updated,
                        ),
                    )
                }
            }
        }.onFailure {
            showUserMessage(TaskUserMessage.CalendarSyncFailed)
        }
    }

    private fun setHealthConnectEnabled(enabled: Boolean) {
        launch {
            userPreferencesRepository.setHealthConnectEnabled(enabled)
            sessionRefresh.request(SessionRefreshKind.HEALTH)
        }
    }

    private fun savePlace(placeKey: String, latitude: Double?, longitude: Double?) {
        launch {
            when (placeCoordinateSaver.save(placeKey, latitude, longitude)) {
                PlaceCoordinateSaver.Outcome.SAVED ->
                    showUserMessage(TaskUserMessage.LocationSaved)
                PlaceCoordinateSaver.Outcome.PERMISSION_NEEDED ->
                    showUserMessage(TaskUserMessage.LocationPermissionNeeded)
            }
        }
    }

    private fun showUserMessage(message: TaskUserMessage) {
        userMessageCenter.show(message)
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
