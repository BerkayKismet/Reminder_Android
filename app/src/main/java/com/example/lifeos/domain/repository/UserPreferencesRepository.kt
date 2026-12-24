package com.example.lifeos.domain.repository

import com.example.lifeos.domain.WorkDay
import com.example.lifeos.domain.WorkWindow
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.MoreTool
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.ThemeMode
import com.example.lifeos.domain.model.TodaySection
import com.example.lifeos.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

interface UserPreferencesRepository {
    val preferencesFlow: Flow<UserPreferences>

    suspend fun setWorkWindows(day: WorkDay, windows: List<WorkWindow>?)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setUseDynamicColor(enabled: Boolean)
    suspend fun setDefaultNotificationTime(time: LocalTime)
    suspend fun setDefaultRemindBeforeMinutes(minutes: Int)
    suspend fun setDefaultCategoryId(categoryId: Long?)
    suspend fun setSnoozeMinutes(minutes: Int)
    suspend fun setAppLockEnabled(enabled: Boolean)
    suspend fun setQuietHoursEnabled(enabled: Boolean)
    suspend fun setQuietHoursStart(time: LocalTime, weekend: Boolean = false)
    suspend fun setQuietHoursEnd(time: LocalTime, weekend: Boolean = false)
    suspend fun setDailyDigestEnabled(enabled: Boolean)
    suspend fun setDailyDigestTime(time: LocalTime)
    suspend fun setDailyDigestCategorySelected(categoryId: Long, selected: Boolean)
    suspend fun setLocationRemindersEnabled(enabled: Boolean)
    suspend fun setAwayModeEnabled(enabled: Boolean)
    suspend fun setAwayReturnDate(date: LocalDate?)
    suspend fun setSyncOptInEnabled(enabled: Boolean)
    suspend fun setSyncCarrier(carrier: SyncCarrier)
    suspend fun setSyncFolderUri(uri: String?)
    suspend fun setVersionedBackupFolderUri(uri: String?)
    suspend fun setWebDavUrl(url: String?)
    suspend fun setWebDavUsername(username: String?)
    suspend fun setAutoSyncInterval(interval: AutoSyncInterval)
    suspend fun setLastG1SyncAtEpochMillis(epochMillis: Long?)
    suspend fun setLastSyncErrorAtEpochMillis(epochMillis: Long?)
    suspend fun setHomeLocation(latitude: Double, longitude: Double)
    suspend fun clearHomeLocation()
    suspend fun setWorkLocation(latitude: Double, longitude: Double)
    suspend fun clearWorkLocation()
    suspend fun setCalendarSyncEnabled(enabled: Boolean)
    suspend fun setCalendarConflictPolicy(policy: CalendarConflictPolicy)
    suspend fun setCalendarSources(readIds: Set<Long>, writeId: Long?)
    suspend fun setCalendarLastSyncAt(epochMillis: Long?)
    suspend fun setHealthConnectEnabled(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setMoreFavorites(tools: List<MoreTool>)
    suspend fun setTodaySectionOrder(sections: List<TodaySection>)
    suspend fun setLastBackupAtEpochMillis(epochMillis: Long?)
    suspend fun setBackupReminderMutedUntilEpochMillis(epochMillis: Long?)
    suspend fun setEveningWindDownDismissedEpochDay(epochDay: Long?)
}
