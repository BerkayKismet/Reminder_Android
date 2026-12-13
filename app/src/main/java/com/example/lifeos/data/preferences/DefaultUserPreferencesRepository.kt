package com.example.lifeos.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.ThemeMode
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

@Singleton
class DefaultUserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : UserPreferencesRepository {
    override val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = ThemeMode.entries.find {
                it.name == prefs[Keys.THEME_MODE]
            } ?: ThemeMode.SYSTEM,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            defaultNotificationTime = prefs.readTime(
                hourKey = Keys.DEFAULT_NOTIFICATION_HOUR,
                minuteKey = Keys.DEFAULT_NOTIFICATION_MINUTE,
                fallback = LocalTime.of(9, 0),
            ),
            defaultRemindBeforeMinutes = prefs[Keys.DEFAULT_REMIND_BEFORE] ?: 0,
            defaultCategoryId = prefs[Keys.DEFAULT_CATEGORY_ID]?.takeIf { it > 0L },
            snoozeMinutes = prefs[Keys.SNOOZE_MINUTES] ?: 10,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
            quietHoursStart = prefs.readTime(
                hourKey = Keys.QUIET_HOURS_START_HOUR,
                minuteKey = Keys.QUIET_HOURS_START_MINUTE,
                fallback = LocalTime.of(22, 0),
            ),
            quietHoursEnd = prefs.readTime(
                hourKey = Keys.QUIET_HOURS_END_HOUR,
                minuteKey = Keys.QUIET_HOURS_END_MINUTE,
                fallback = LocalTime.of(7, 0),
            ),
            dailyDigestEnabled = prefs[Keys.DAILY_DIGEST_ENABLED] ?: false,
            dailyDigestTime = prefs.readTime(
                hourKey = Keys.DAILY_DIGEST_HOUR,
                minuteKey = Keys.DAILY_DIGEST_MINUTE,
                fallback = LocalTime.of(8, 0),
            ),
            locationRemindersEnabled = prefs[Keys.LOCATION_REMINDERS_ENABLED] ?: false,
            homeLatitude = prefs[Keys.HOME_LATITUDE],
            homeLongitude = prefs[Keys.HOME_LONGITUDE],
            workLatitude = prefs[Keys.WORK_LATITUDE],
            workLongitude = prefs[Keys.WORK_LONGITUDE],
            syncOptInEnabled = prefs[Keys.SYNC_OPT_IN_ENABLED] ?: false,
            syncCarrier = SyncCarrier.fromStorage(prefs[Keys.SYNC_CARRIER]),
            syncFolderUri = prefs[Keys.SYNC_FOLDER_URI],
            webDavUrl = prefs[Keys.WEBDAV_URL],
            webDavUsername = prefs[Keys.WEBDAV_USERNAME],
            autoSyncInterval = AutoSyncInterval.fromStorage(prefs[Keys.AUTO_SYNC_INTERVAL]),
            calendarSyncEnabled = prefs[Keys.CALENDAR_SYNC_ENABLED] ?: false,
            calendarConflictPolicy = CalendarConflictPolicy.fromStorage(
                prefs[Keys.CALENDAR_CONFLICT_POLICY],
            ),
            calendarId = prefs[Keys.CALENDAR_ID]?.takeIf { it > 0L },
            calendarLastSyncAt = prefs[Keys.CALENDAR_LAST_SYNC_AT]?.takeIf { it > 0L },
            healthConnectEnabled = prefs[Keys.HEALTH_CONNECT_ENABLED] ?: false,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setUseDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setDefaultNotificationTime(time: LocalTime) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_NOTIFICATION_HOUR] = time.hour
            prefs[Keys.DEFAULT_NOTIFICATION_MINUTE] = time.minute
        }
    }

    override suspend fun setDefaultRemindBeforeMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_REMIND_BEFORE] = minutes }
    }

    override suspend fun setDefaultCategoryId(categoryId: Long?) {
        context.dataStore.edit { prefs ->
            if ((categoryId == null) || (categoryId <= 0L)) {
                prefs.remove(Keys.DEFAULT_CATEGORY_ID)
            } else {
                prefs[Keys.DEFAULT_CATEGORY_ID] = categoryId
            }
        }
    }

    override suspend fun setSnoozeMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SNOOZE_MINUTES] = minutes.coerceAtLeast(1) }
    }

    override suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    override suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.QUIET_HOURS_ENABLED] = enabled }
    }

    override suspend fun setQuietHoursStart(time: LocalTime) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QUIET_HOURS_START_HOUR] = time.hour
            prefs[Keys.QUIET_HOURS_START_MINUTE] = time.minute
        }
    }

    override suspend fun setQuietHoursEnd(time: LocalTime) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QUIET_HOURS_END_HOUR] = time.hour
            prefs[Keys.QUIET_HOURS_END_MINUTE] = time.minute
        }
    }

    override suspend fun setDailyDigestEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_DIGEST_ENABLED] = enabled }
    }

    override suspend fun setDailyDigestTime(time: LocalTime) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_DIGEST_HOUR] = time.hour
            prefs[Keys.DAILY_DIGEST_MINUTE] = time.minute
        }
    }

    override suspend fun setLocationRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCATION_REMINDERS_ENABLED] = enabled }
    }

    override suspend fun setSyncOptInEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SYNC_OPT_IN_ENABLED] = enabled }
    }

    override suspend fun setSyncCarrier(carrier: SyncCarrier) {
        context.dataStore.edit { it[Keys.SYNC_CARRIER] = carrier.name }
    }

    override suspend fun setSyncFolderUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.SYNC_FOLDER_URI)
            } else {
                prefs[Keys.SYNC_FOLDER_URI] = uri
            }
        }
    }

    override suspend fun setWebDavUrl(url: String?) {
        context.dataStore.edit { prefs ->
            if (url.isNullOrBlank()) {
                prefs.remove(Keys.WEBDAV_URL)
            } else {
                prefs[Keys.WEBDAV_URL] = url.trim()
            }
        }
    }

    override suspend fun setWebDavUsername(username: String?) {
        context.dataStore.edit { prefs ->
            if (username.isNullOrBlank()) {
                prefs.remove(Keys.WEBDAV_USERNAME)
            } else {
                prefs[Keys.WEBDAV_USERNAME] = username.trim()
            }
        }
    }

    override suspend fun setAutoSyncInterval(interval: AutoSyncInterval) {
        context.dataStore.edit { it[Keys.AUTO_SYNC_INTERVAL] = interval.name }
    }

    override suspend fun setHomeLocation(latitude: Double, longitude: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOME_LATITUDE] = latitude
            prefs[Keys.HOME_LONGITUDE] = longitude
        }
    }

    override suspend fun clearHomeLocation() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.HOME_LATITUDE)
            prefs.remove(Keys.HOME_LONGITUDE)
        }
    }

    override suspend fun setWorkLocation(latitude: Double, longitude: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WORK_LATITUDE] = latitude
            prefs[Keys.WORK_LONGITUDE] = longitude
        }
    }

    override suspend fun clearWorkLocation() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.WORK_LATITUDE)
            prefs.remove(Keys.WORK_LONGITUDE)
        }
    }

    override suspend fun setCalendarSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CALENDAR_SYNC_ENABLED] = enabled }
    }

    override suspend fun setCalendarConflictPolicy(policy: CalendarConflictPolicy) {
        context.dataStore.edit { it[Keys.CALENDAR_CONFLICT_POLICY] = policy.name }
    }

    override suspend fun setCalendarId(calendarId: Long?) {
        context.dataStore.edit { prefs ->
            if ((calendarId == null) || (calendarId <= 0L)) {
                prefs.remove(Keys.CALENDAR_ID)
            } else {
                prefs[Keys.CALENDAR_ID] = calendarId
            }
        }
    }

    override suspend fun setCalendarLastSyncAt(epochMillis: Long?) {
        context.dataStore.edit { prefs ->
            if ((epochMillis == null) || (epochMillis <= 0L)) {
                prefs.remove(Keys.CALENDAR_LAST_SYNC_AT)
            } else {
                prefs[Keys.CALENDAR_LAST_SYNC_AT] = epochMillis
            }
        }
    }

    override suspend fun setHealthConnectEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HEALTH_CONNECT_ENABLED] = enabled }
    }

    private fun Preferences.readTime(
        hourKey: Preferences.Key<Int>,
        minuteKey: Preferences.Key<Int>,
        fallback: LocalTime,
    ): LocalTime = runCatching {
        LocalTime.of(this[hourKey] ?: fallback.hour, this[minuteKey] ?: fallback.minute)
    }.getOrDefault(fallback)

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val DEFAULT_NOTIFICATION_HOUR = intPreferencesKey("default_notification_hour")
        val DEFAULT_NOTIFICATION_MINUTE = intPreferencesKey("default_notification_minute")
        val DEFAULT_REMIND_BEFORE = intPreferencesKey("default_remind_before")
        val DEFAULT_CATEGORY_ID = longPreferencesKey("default_category_id")
        val SNOOZE_MINUTES = intPreferencesKey("snooze_minutes")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_START_HOUR = intPreferencesKey("quiet_hours_start_hour")
        val QUIET_HOURS_START_MINUTE = intPreferencesKey("quiet_hours_start_minute")
        val QUIET_HOURS_END_HOUR = intPreferencesKey("quiet_hours_end_hour")
        val QUIET_HOURS_END_MINUTE = intPreferencesKey("quiet_hours_end_minute")
        val DAILY_DIGEST_ENABLED = booleanPreferencesKey("daily_digest_enabled")
        val DAILY_DIGEST_HOUR = intPreferencesKey("daily_digest_hour")
        val DAILY_DIGEST_MINUTE = intPreferencesKey("daily_digest_minute")
        val LOCATION_REMINDERS_ENABLED = booleanPreferencesKey("location_reminders_enabled")
        val HOME_LATITUDE = doublePreferencesKey("home_latitude")
        val HOME_LONGITUDE = doublePreferencesKey("home_longitude")
        val WORK_LATITUDE = doublePreferencesKey("work_latitude")
        val WORK_LONGITUDE = doublePreferencesKey("work_longitude")
        val SYNC_OPT_IN_ENABLED = booleanPreferencesKey("sync_opt_in_enabled")
        val SYNC_CARRIER = stringPreferencesKey("sync_carrier")
        val SYNC_FOLDER_URI = stringPreferencesKey("sync_folder_uri")
        val WEBDAV_URL = stringPreferencesKey("webdav_url")
        val WEBDAV_USERNAME = stringPreferencesKey("webdav_username")
        val AUTO_SYNC_INTERVAL = stringPreferencesKey("auto_sync_interval")
        val CALENDAR_SYNC_ENABLED = booleanPreferencesKey("calendar_sync_enabled")
        val CALENDAR_CONFLICT_POLICY = stringPreferencesKey("calendar_conflict_policy")
        val CALENDAR_ID = longPreferencesKey("calendar_id")
        val CALENDAR_LAST_SYNC_AT = longPreferencesKey("calendar_last_sync_at")
        val HEALTH_CONNECT_ENABLED = booleanPreferencesKey("health_connect_enabled")
    }
}
