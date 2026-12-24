package com.example.lifeos.domain

import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.ThemeMode
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.UserPreferencesRepository
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeUserPreferencesRepository(
    initial: UserPreferences,
) : UserPreferencesRepository {
    private val state = MutableStateFlow(initial)
    val current: UserPreferences get() = state.value

    override val preferencesFlow: Flow<UserPreferences> = state

    override suspend fun setWorkWindows(day: WorkDay, windows: List<WorkWindow>?) {
        val rules = current.workAvailability.rules
        state.value = current.copy(workAvailability = WorkAvailability(
            if (windows == null) rules - day else rules + (day to windows),
        ))
    }

    override suspend fun setThemeMode(mode: ThemeMode) = Unit
    override suspend fun setUseDynamicColor(enabled: Boolean) = Unit
    override suspend fun setDefaultNotificationTime(time: LocalTime) = Unit
    override suspend fun setDefaultRemindBeforeMinutes(minutes: Int) = Unit
    override suspend fun setDefaultCategoryId(categoryId: Long?) = Unit
    override suspend fun setSnoozeMinutes(minutes: Int) = Unit
    override suspend fun setAppLockEnabled(enabled: Boolean) = Unit
    override suspend fun setQuietHoursEnabled(enabled: Boolean) = Unit
    override suspend fun setQuietHoursStart(time: LocalTime, weekend: Boolean) = Unit
    override suspend fun setQuietHoursEnd(time: LocalTime, weekend: Boolean) = Unit
    override suspend fun setDailyDigestEnabled(enabled: Boolean) = Unit
    override suspend fun setDailyDigestTime(time: LocalTime) = Unit
    override suspend fun setDailyDigestCategorySelected(categoryId: Long, selected: Boolean) = Unit
    override suspend fun setLocationRemindersEnabled(enabled: Boolean) = Unit
    override suspend fun setAwayModeEnabled(enabled: Boolean) = Unit
    override suspend fun setAwayReturnDate(date: java.time.LocalDate?) = Unit
    override suspend fun setSyncOptInEnabled(enabled: Boolean) = Unit
    override suspend fun setSyncCarrier(carrier: SyncCarrier) = Unit
    override suspend fun setSyncFolderUri(uri: String?) = Unit
    override suspend fun setVersionedBackupFolderUri(uri: String?) = Unit
    override suspend fun setWebDavUrl(url: String?) = Unit
    override suspend fun setWebDavUsername(username: String?) = Unit
    override suspend fun setLastG1SyncAtEpochMillis(epochMillis: Long?) = Unit
    override suspend fun setLastSyncErrorAtEpochMillis(epochMillis: Long?) = Unit
    override suspend fun setAutoSyncInterval(interval: AutoSyncInterval) = Unit
    override suspend fun setHomeLocation(latitude: Double, longitude: Double) {
        state.value = state.value.copy(homeLatitude = latitude, homeLongitude = longitude)
    }

    override suspend fun clearHomeLocation() {
        state.value = state.value.copy(homeLatitude = null, homeLongitude = null)
    }

    override suspend fun setWorkLocation(latitude: Double, longitude: Double) {
        state.value = state.value.copy(workLatitude = latitude, workLongitude = longitude)
    }

    override suspend fun clearWorkLocation() {
        state.value = state.value.copy(workLatitude = null, workLongitude = null)
    }

    override suspend fun setCalendarSyncEnabled(enabled: Boolean) = Unit
    override suspend fun setCalendarConflictPolicy(policy: CalendarConflictPolicy) = Unit
    override suspend fun setCalendarSources(readIds: Set<Long>, writeId: Long?) = Unit
    override suspend fun setCalendarLastSyncAt(epochMillis: Long?) = Unit
    override suspend fun setHealthConnectEnabled(enabled: Boolean) = Unit
    override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
    override suspend fun setMoreFavorites(tools: List<com.example.lifeos.domain.model.MoreTool>) = Unit
    override suspend fun setTodaySectionOrder(sections: List<com.example.lifeos.domain.model.TodaySection>) = Unit
    override suspend fun setLastBackupAtEpochMillis(epochMillis: Long?) = Unit
    override suspend fun setBackupReminderMutedUntilEpochMillis(epochMillis: Long?) = Unit
    override suspend fun setEveningWindDownDismissedEpochDay(epochDay: Long?) = Unit
}
