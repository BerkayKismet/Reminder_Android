package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.ThemeMode
import com.example.lifeos.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import java.time.LocalTime

interface UserPreferencesRepository {
    val preferencesFlow: Flow<UserPreferences>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setUseDynamicColor(enabled: Boolean)
    suspend fun setDefaultNotificationTime(time: LocalTime)
    suspend fun setDefaultRemindBeforeMinutes(minutes: Int)
    suspend fun setDefaultCategoryId(categoryId: Long?)
    suspend fun setSnoozeMinutes(minutes: Int)
    suspend fun setAppLockEnabled(enabled: Boolean)
    suspend fun setQuietHoursEnabled(enabled: Boolean)
    suspend fun setQuietHoursStart(time: LocalTime)
    suspend fun setQuietHoursEnd(time: LocalTime)
    suspend fun setDailyDigestEnabled(enabled: Boolean)
    suspend fun setDailyDigestTime(time: LocalTime)
    suspend fun setLocationRemindersEnabled(enabled: Boolean)
    suspend fun setSyncOptInEnabled(enabled: Boolean)
    suspend fun setSyncCarrier(carrier: SyncCarrier)
    suspend fun setSyncFolderUri(uri: String?)
    suspend fun setWebDavUrl(url: String?)
    suspend fun setWebDavUsername(username: String?)
    suspend fun setAutoSyncInterval(interval: AutoSyncInterval)
    suspend fun setHomeLocation(latitude: Double, longitude: Double)
    suspend fun clearHomeLocation()
    suspend fun setWorkLocation(latitude: Double, longitude: Double)
    suspend fun clearWorkLocation()
    suspend fun setCalendarSyncEnabled(enabled: Boolean)
    suspend fun setCalendarConflictPolicy(policy: CalendarConflictPolicy)
    suspend fun setCalendarId(calendarId: Long?)
    suspend fun setCalendarLastSyncAt(epochMillis: Long?)
    suspend fun setHealthConnectEnabled(enabled: Boolean)
}
