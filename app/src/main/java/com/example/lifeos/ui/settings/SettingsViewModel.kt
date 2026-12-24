package com.example.lifeos.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.BackupFreshness
import com.example.lifeos.domain.backup.BackupWrongPassphraseException
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.EncryptedSnapshotSync
import com.example.lifeos.domain.sync.PreparedSyncPull
import com.example.lifeos.domain.sync.SyncConnectionProbe
import com.example.lifeos.domain.sync.SyncConnectionProbeResult
import com.example.lifeos.domain.sync.SyncConnectionRules
import com.example.lifeos.domain.sync.SyncResult
import com.example.lifeos.domain.sync.SyncSettingsGateway
import com.example.lifeos.domain.calendar.DeviceCalendarGateway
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val snapshotSync: EncryptedSnapshotSync,
    private val syncSettings: SyncSettingsGateway,
    private val syncConnectionProbe: SyncConnectionProbe,
    private val dailyDigestScheduler: DailyDigestScheduler,
    private val syncDeviceCalendarUseCase: SyncDeviceCalendarUseCase,
    private val deviceCalendarGateway: DeviceCalendarGateway,
    private val contextReminderSync: ContextReminderSync,
    private val placeCoordinateSaver: PlaceCoordinateSaver,
    private val sessionRefresh: SessionRefresh,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    val userMessage: StateFlow<TaskUserMessage?> = userMessageCenter.message

    private val _uiState = MutableStateFlow(
        SettingsUiState(hasWebDavPassword = syncSettings.hasWebDavPassword()),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var pendingPull: PreparedSyncPull.Ready? = null
    private var pullJob: Job? = null
    private val calendarMutex = Mutex()

    init {
        refreshSyncConnection(notifyUser = false)
    }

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
            SettingsUserAction.CheckSyncConnection -> refreshSyncConnection(notifyUser = true)
            is SettingsUserAction.SetQuietHoursEnabled ->
                launch { userPreferencesRepository.setQuietHoursEnabled(action.enabled) }
            is SettingsUserAction.SetQuietHoursStart ->
                launch { userPreferencesRepository.setQuietHoursStart(action.time, action.weekend) }
            is SettingsUserAction.SetQuietHoursEnd ->
                launch { userPreferencesRepository.setQuietHoursEnd(action.time, action.weekend) }
            is SettingsUserAction.SetDailyDigestEnabled -> setDailyDigestEnabled(action.enabled)
            is SettingsUserAction.SetDailyDigestTime -> setDailyDigestTime(action.time)
            is SettingsUserAction.SetDailyDigestCategorySelected -> launch {
                userPreferencesRepository.setDailyDigestCategorySelected(action.categoryId, action.selected)
            }
            is SettingsUserAction.SetLocationRemindersEnabled ->
                setLocationRemindersEnabled(action.enabled)
            is SettingsUserAction.SetAwayReturnDate ->
                launch { userPreferencesRepository.setAwayReturnDate(action.date) }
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
            SettingsUserAction.LoadCalendarSources -> loadCalendarSources()
            is SettingsUserAction.SaveCalendarSources -> launch {
                calendarMutex.withLock {
                    userPreferencesRepository.setCalendarSources(action.readIds, action.writeId)
                }
            }
            SettingsUserAction.SyncDeviceCalendarNow -> syncDeviceCalendarNow()
            is SettingsUserAction.SetHealthConnectEnabled ->
                setHealthConnectEnabled(action.enabled)
            is SettingsUserAction.SetOnboardingCompleted ->
                launch { userPreferencesRepository.setOnboardingCompleted(action.completed) }
            is SettingsUserAction.SetTodaySectionOrder -> launch {
                val saved = try {
                    userPreferencesRepository.setTodaySectionOrder(action.sections)
                    true
                } catch (_: java.io.IOException) {
                    false
                }
                action.onSaved(saved)
            }
            is SettingsUserAction.SetMoreFavorites ->
                launch { userPreferencesRepository.setMoreFavorites(action.tools) }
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
            syncSettings.rescheduleAutoSync()
            refreshSyncConnection(notifyUser = false)
        }
    }

    private fun setSyncCarrier(carrier: SyncCarrier) {
        launch {
            userPreferencesRepository.setSyncCarrier(carrier)
            syncSettings.rescheduleAutoSync()
            refreshSyncConnection(notifyUser = false)
        }
    }

    private fun setSyncFolderUri(uri: String?) {
        launch {
            if (uri != null) {
                runCatching { syncSettings.takeFolderPermission(uri) }
            }
            userPreferencesRepository.setSyncFolderUri(uri)
            syncSettings.rescheduleAutoSync()
            // S8: erişim yenilenince hedef tekrar kontrol edilir.
            refreshSyncConnection(notifyUser = uri != null)
        }
    }

    private fun setWebDavUrl(url: String?) {
        launch {
            userPreferencesRepository.setWebDavUrl(url?.trim()?.takeIf { it.isNotEmpty() })
            syncSettings.rescheduleAutoSync()
            refreshSyncConnection(notifyUser = false)
        }
    }

    private fun setWebDavUsername(username: String?) {
        launch {
            userPreferencesRepository.setWebDavUsername(
                username?.trim()?.takeIf { it.isNotEmpty() },
            )
            syncSettings.rescheduleAutoSync()
            refreshSyncConnection(notifyUser = false)
        }
    }

    private fun saveWebDavPassword(password: String) {
        launch {
            val secret = password.toCharArray()
            try {
                syncSettings.saveWebDavPassword(secret)
            } finally {
                secret.fill('\u0000')
            }
            _uiState.update { it.copy(hasWebDavPassword = true) }
            syncSettings.rescheduleAutoSync()
            showUserMessage(TaskUserMessage.WebDavPasswordSaved)
            refreshSyncConnection(notifyUser = true)
        }
    }

    private fun clearWebDavPassword() {
        launch {
            syncSettings.clearWebDavPassword()
            _uiState.update { it.copy(hasWebDavPassword = false) }
            syncSettings.rescheduleAutoSync()
            showUserMessage(TaskUserMessage.WebDavPasswordCleared)
            refreshSyncConnection(notifyUser = false)
        }
    }

    private fun refreshSyncConnection(notifyUser: Boolean) {
        launch {
            _uiState.update { it.copy(syncConnectionChecking = true) }
            val prefs = userPreferencesRepository.preferencesFlow.first()
            val probe = syncConnectionProbe.probe()
            val stamps = SyncConnectionRules.timestampsAfterProbe(
                lastSuccessAtEpochMillis = prefs.lastG1SyncAtEpochMillis,
                lastErrorAtEpochMillis = prefs.lastSyncErrorAtEpochMillis,
                probe = probe,
                nowEpochMillis = System.currentTimeMillis(),
            )
            userPreferencesRepository.setLastSyncErrorAtEpochMillis(stamps.lastErrorAtEpochMillis)
            val view = SyncConnectionRules.view(
                probe = probe,
                lastSuccessAtEpochMillis = stamps.lastSuccessAtEpochMillis,
                lastErrorAtEpochMillis = stamps.lastErrorAtEpochMillis,
            )
            _uiState.update {
                it.copy(
                    syncConnection = view,
                    syncConnectionChecking = false,
                )
            }
            if (notifyUser) {
                when (probe) {
                    SyncConnectionProbeResult.Ok ->
                        showUserMessage(TaskUserMessage.SyncConnectionOk)
                    is SyncConnectionProbeResult.Broken ->
                        showUserMessage(TaskUserMessage.SyncConnectionBroken)
                    SyncConnectionProbeResult.NotConfigured -> Unit
                }
            }
        }
    }

    private fun setAutoSyncInterval(interval: AutoSyncInterval) {
        launch {
            userPreferencesRepository.setAutoSyncInterval(interval)
            syncSettings.rescheduleAutoSync()
        }
    }

    private fun saveAutoSyncPassphrase(passphrase: String) {
        launch {
            val secret = passphrase.toCharArray()
            try {
                syncSettings.saveAutoSyncPassphrase(secret)
            } finally {
                secret.fill('\u0000')
            }
            syncSettings.rescheduleAutoSync()
            showUserMessage(TaskUserMessage.AutoSyncPassphraseSaved)
        }
    }

    private fun clearAutoSyncPassphrase() {
        launch {
            syncSettings.clearAutoSyncPassphrase()
            syncSettings.rescheduleAutoSync()
            showUserMessage(TaskUserMessage.AutoSyncPassphraseCleared)
        }
    }

    private fun syncPushEncrypted(passphrase: String) {
        launch {
            val secret = passphrase.toCharArray()
            try {
                val message = when (snapshotSync.uploadManually(secret)) {
                    SyncResult.Success -> TaskUserMessage.SyncPushSuccess
                    SyncResult.Skipped -> TaskUserMessage.SyncSkipped
                    is SyncResult.Failed -> TaskUserMessage.SyncFailed
                }
                showUserMessage(message)
                if (message == TaskUserMessage.SyncFailed ||
                    message == TaskUserMessage.SyncPushSuccess
                ) {
                    refreshSyncConnection(notifyUser = false)
                }
            } catch (error: Exception) {
                showSyncError(error)
                refreshSyncConnection(notifyUser = false)
            } finally {
                secret.fill('\u0000')
            }
        }
    }

    private fun syncPullEncrypted(passphrase: String) {
        cancelSyncPullPreview()
        pullJob = viewModelScope.launch {
            val secret = passphrase.toCharArray()
            try {
                when (val result = snapshotSync.preparePull(secret)) {
                    PreparedSyncPull.Skipped -> showUserMessage(TaskUserMessage.SyncSkipped)
                    PreparedSyncPull.Empty -> showUserMessage(TaskUserMessage.SyncEmpty)
                    PreparedSyncPull.Failed -> {
                        showUserMessage(TaskUserMessage.SyncFailed)
                        refreshSyncConnection(notifyUser = false)
                    }
                    is PreparedSyncPull.Ready -> {
                        pendingPull = result
                        _uiState.update { it.copy(syncConflictPreview = result.preview) }
                    }
                }
            } catch (error: Exception) {
                showSyncError(error)
                refreshSyncConnection(notifyUser = false)
            } finally {
                secret.fill('\u0000')
            }
        }
    }

    private fun confirmSyncPull() {
        val prepared = pendingPull ?: return
        cancelSyncPullPreview()
        launch {
            try {
                val count = snapshotSync.confirmPull(prepared)
                if (count == null) {
                    showUserMessage(TaskUserMessage.SyncSkipped)
                } else {
                    sessionRefresh.request(SessionRefreshKind.TASKS)
                    showUserMessage(TaskUserMessage.BackupImportSuccess(count))
                }
            } catch (error: Exception) {
                showSyncError(error)
            }
        }
    }

    private fun cancelSyncPullPreview() {
        pullJob?.cancel()
        pullJob = null
        pendingPull = null
        _uiState.update { it.copy(syncConflictPreview = null) }
    }

    private fun showSyncError(error: Exception) {
        if (error is CancellationException) throw error
        showUserMessage(
            if (error is BackupWrongPassphraseException) TaskUserMessage.BackupWrongPassphrase
            else TaskUserMessage.SyncFailed,
        )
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
            calendarMutex.withLock {
                userPreferencesRepository.setCalendarSyncEnabled(enabled)
                if (!enabled) _uiState.update { it.copy(calendarSources = null) }
            }
        }
    }

    private fun setCalendarConflictPolicy(policy: CalendarConflictPolicy) {
        launch {
            userPreferencesRepository.setCalendarConflictPolicy(policy)
        }
    }

    private fun loadCalendarSources() {
        if (uiState.value.calendarLoading) return
        launch {
            _uiState.update { it.copy(calendarLoading = true, calendarSources = null) }
            try {
                calendarMutex.withLock {
                    if (userPreferencesRepository.preferencesFlow.first().calendarSyncEnabled &&
                        deviceCalendarGateway.canRead()
                    ) {
                        val calendars = deviceCalendarGateway.listCalendars()
                        _uiState.update { it.copy(calendarSources = calendars) }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: SecurityException) {
                showUserMessage(TaskUserMessage.CalendarPermissionNeeded)
            } catch (_: Exception) {
                showUserMessage(TaskUserMessage.CalendarSyncFailed)
            } finally {
                _uiState.update { it.copy(calendarLoading = false) }
            }
        }
    }

    private fun syncDeviceCalendarNow() {
        if (uiState.value.calendarSyncRunning) return
        launch {
            _uiState.update { it.copy(calendarSyncRunning = true) }
            try {
                calendarMutex.withLock { syncDeviceCalendar() }
            } finally {
                _uiState.update { it.copy(calendarSyncRunning = false) }
            }
        }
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
            if (it is CancellationException) throw it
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
