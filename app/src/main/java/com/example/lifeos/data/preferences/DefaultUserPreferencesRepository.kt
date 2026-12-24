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
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.lifeos.domain.WorkAvailability
import com.example.lifeos.domain.WorkDay
import com.example.lifeos.domain.WorkWindow
import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.MoreTool
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.ThemeMode
import com.example.lifeos.domain.model.TodaySection
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.sync.SyncCheckpointStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

internal val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")
internal val digestEnabledKey = booleanPreferencesKey("daily_digest_enabled")

@Singleton
class DefaultUserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : UserPreferencesRepository, SyncCheckpointStore {
    private val workAvailabilityKey = stringSetPreferencesKey("work_availability")

    override suspend fun setWorkWindows(day: WorkDay, windows: List<WorkWindow>?) {
        require(windows == null || WorkAvailability.validWindows(windows))
        context.dataStore.edit { prefs ->
            val current = WorkAvailabilityCodec.decode(prefs[workAvailabilityKey].orEmpty()).rules
            val updated = if (windows == null) current - day else current + (day to windows)
            prefs[workAvailabilityKey] = WorkAvailabilityCodec.encode(updated)
        }
    }

    override val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val weekdayStart = prefs.readTime(Keys.QUIET_HOURS_START_HOUR, Keys.QUIET_HOURS_START_MINUTE, LocalTime.of(22, 0))
        val weekdayEnd = prefs.readTime(Keys.QUIET_HOURS_END_HOUR, Keys.QUIET_HOURS_END_MINUTE, LocalTime.of(7, 0))
        UserPreferences(
            workAvailability = WorkAvailabilityCodec.decode(prefs[workAvailabilityKey].orEmpty()),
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
            quietHoursStart = weekdayStart,
            quietHoursEnd = weekdayEnd,
            quietHoursWeekendStart = prefs[Keys.QUIET_HOURS_WEEKEND_START]?.let { LocalTime.ofSecondOfDay(it * 60L) }
                ?: weekdayStart,
            quietHoursWeekendEnd = prefs[Keys.QUIET_HOURS_WEEKEND_END]?.let { LocalTime.ofSecondOfDay(it * 60L) }
                ?: weekdayEnd,
            dailyDigestEnabled = prefs[digestEnabledKey] ?: false,
            dailyDigestCategoryIds = prefs[digestCategoryIdsKey].orEmpty().mapNotNull(String::toLongOrNull).toSet(),
            dailyDigestTime = prefs.readTime(
                hourKey = Keys.DAILY_DIGEST_HOUR,
                minuteKey = Keys.DAILY_DIGEST_MINUTE,
                fallback = LocalTime.of(8, 0),
            ),
            locationRemindersEnabled = prefs[Keys.LOCATION_REMINDERS_ENABLED] ?: false,
            awayModeEnabled = prefs[Keys.AWAY_MODE_ENABLED] ?: false,
            awayReturnDate = prefs[Keys.AWAY_RETURN_DATE]?.let(LocalDate::ofEpochDay),
            awayStartedAt = prefs[Keys.AWAY_STARTED_AT] ?: 0L,
            homeLatitude = prefs[Keys.HOME_LATITUDE],
            homeLongitude = prefs[Keys.HOME_LONGITUDE],
            workLatitude = prefs[Keys.WORK_LATITUDE],
            workLongitude = prefs[Keys.WORK_LONGITUDE],
            syncOptInEnabled = prefs[Keys.SYNC_OPT_IN_ENABLED] ?: false,
            syncCarrier = SyncCarrier.fromStorage(prefs[Keys.SYNC_CARRIER]),
            syncFolderUri = prefs[Keys.SYNC_FOLDER_URI],
            versionedBackupFolderUri = prefs[Keys.VERSIONED_BACKUP_FOLDER_URI],
            webDavUrl = prefs[Keys.WEBDAV_URL],
            webDavUsername = prefs[Keys.WEBDAV_USERNAME],
            autoSyncInterval = AutoSyncInterval.fromStorage(prefs[Keys.AUTO_SYNC_INTERVAL]),
            lastG1SyncAtEpochMillis = prefs[Keys.LAST_G1_SYNC_AT]?.takeIf { it > 0L },
            lastSyncErrorAtEpochMillis = prefs[Keys.LAST_SYNC_ERROR_AT]?.takeIf { it > 0L },
            calendarSyncEnabled = prefs[Keys.CALENDAR_SYNC_ENABLED] ?: false,
            calendarConflictPolicy = CalendarConflictPolicy.fromStorage(
                prefs[Keys.CALENDAR_CONFLICT_POLICY],
            ),
            calendarId = prefs[Keys.CALENDAR_ID]?.takeIf { it > 0L },
            calendarReadIds = prefs[Keys.CALENDAR_READ_IDS]
                ?.mapNotNull { it.toLongOrNull()?.takeIf { id -> id > 0L } }
                ?.toSet()
                // Preserve the previous two-way selection on existing installs.
                ?: setOfNotNull(prefs[Keys.CALENDAR_ID]?.takeIf { it > 0L }),
            calendarLastSyncAt = prefs[Keys.CALENDAR_LAST_SYNC_AT]?.takeIf { it > 0L },
            healthConnectEnabled = prefs[Keys.HEALTH_CONNECT_ENABLED] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            moreFavorites = MoreTool.decodeFavorites(prefs[Keys.MORE_FAVORITES]),
            todaySectionOrder = TodaySection.decodeOrder(prefs[Keys.TODAY_SECTION_ORDER]),
            lastBackupAtEpochMillis = prefs[Keys.LAST_BACKUP_AT]?.takeIf { it > 0L },
            backupReminderMutedUntilEpochMillis =
                prefs[Keys.BACKUP_REMINDER_MUTED_UNTIL]?.takeIf { it > 0L },
            eveningWindDownDismissedEpochDay =
                prefs[Keys.EVENING_WIND_DOWN_DISMISSED_DAY],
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

    override suspend fun setQuietHoursStart(time: LocalTime, weekend: Boolean) {
        context.dataStore.edit { prefs ->
            if (weekend) {
                prefs[Keys.QUIET_HOURS_WEEKEND_START] = time.toSecondOfDay() / 60
            } else {
                prefs[Keys.QUIET_HOURS_START_HOUR] = time.hour
                prefs[Keys.QUIET_HOURS_START_MINUTE] = time.minute
            }
        }
    }

    override suspend fun setQuietHoursEnd(time: LocalTime, weekend: Boolean) {
        context.dataStore.edit { prefs ->
            if (weekend) {
                prefs[Keys.QUIET_HOURS_WEEKEND_END] = time.toSecondOfDay() / 60
            } else {
                prefs[Keys.QUIET_HOURS_END_HOUR] = time.hour
                prefs[Keys.QUIET_HOURS_END_MINUTE] = time.minute
            }
        }
    }

    override suspend fun setDailyDigestEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[digestEnabledKey] = enabled
            if (!enabled) prefs.remove(digestQueueKey)
        }
    }

    override suspend fun setDailyDigestCategorySelected(categoryId: Long, selected: Boolean) {
        val id = categoryId.toString()
        context.dataStore.edit { prefs ->
            val ids = prefs[digestCategoryIdsKey].orEmpty()
            prefs[digestCategoryIdsKey] = if (selected) ids + id else ids - id
            if (!selected) {
                prefs[digestQueueKey] = prefs[digestQueueKey].orEmpty().filterNot { it.substringBefore('|') == id }.toSet()
            }
        }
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

    override suspend fun setAwayModeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AWAY_MODE_ENABLED] = enabled
            prefs.remove(Keys.AWAY_RETURN_DATE)
            if (enabled) prefs[Keys.AWAY_STARTED_AT] = System.currentTimeMillis()
        }
    }

    override suspend fun setAwayReturnDate(date: LocalDate?) {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.AWAY_MODE_ENABLED] != true) return@edit
            if (date != null) {
                prefs[Keys.AWAY_RETURN_DATE] = date.toEpochDay()
            } else {
                prefs.remove(Keys.AWAY_RETURN_DATE)
            }
        }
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

    override suspend fun setVersionedBackupFolderUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.VERSIONED_BACKUP_FOLDER_URI)
            } else {
                prefs[Keys.VERSIONED_BACKUP_FOLDER_URI] = uri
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

    override suspend fun setLastG1SyncAtEpochMillis(epochMillis: Long?) {
        context.dataStore.edit { prefs ->
            if ((epochMillis == null) || (epochMillis <= 0L)) {
                prefs.remove(Keys.LAST_G1_SYNC_AT)
            } else {
                prefs[Keys.LAST_G1_SYNC_AT] = epochMillis
            }
        }
    }

    override suspend fun setLastSyncErrorAtEpochMillis(epochMillis: Long?) {
        context.dataStore.edit { prefs ->
            if ((epochMillis == null) || (epochMillis <= 0L)) {
                prefs.remove(Keys.LAST_SYNC_ERROR_AT)
            } else {
                prefs[Keys.LAST_SYNC_ERROR_AT] = epochMillis
            }
        }
    }

    override suspend fun readSyncCheckpoint(): String? =
        context.dataStore.data.first()[Keys.SYNC_CHECKPOINT]

    override suspend fun recordSyncCheckpoint(fingerprint: String, epochMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SYNC_CHECKPOINT] = fingerprint
            prefs[Keys.LAST_G1_SYNC_AT] = epochMillis
            prefs.remove(Keys.LAST_SYNC_ERROR_AT)
        }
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

    override suspend fun setCalendarSources(readIds: Set<Long>, writeId: Long?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CALENDAR_READ_IDS] = readIds.filter { it > 0L }.map(Long::toString).toSet()
            if (writeId != null && writeId > 0L) {
                prefs[Keys.CALENDAR_ID] = writeId
            } else {
                prefs.remove(Keys.CALENDAR_ID)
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

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setTodaySectionOrder(sections: List<TodaySection>) {
        context.dataStore.edit { prefs ->
            if (sections == TodaySection.defaultOrder) {
                prefs.remove(Keys.TODAY_SECTION_ORDER)
            } else {
                prefs[Keys.TODAY_SECTION_ORDER] = TodaySection.encodeOrder(sections)
            }
        }
    }

    override suspend fun setMoreFavorites(tools: List<MoreTool>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MORE_FAVORITES] = tools.distinct().take(MoreTool.MAX_FAVORITES)
                .joinToString(",") { it.name }
        }
    }

    override suspend fun setLastBackupAtEpochMillis(epochMillis: Long?) {
        context.dataStore.edit { prefs ->
            if ((epochMillis == null) || (epochMillis <= 0L)) {
                prefs.remove(Keys.LAST_BACKUP_AT)
            } else {
                prefs[Keys.LAST_BACKUP_AT] = epochMillis
                prefs.remove(Keys.BACKUP_REMINDER_MUTED_UNTIL)
            }
        }
    }

    override suspend fun setBackupReminderMutedUntilEpochMillis(epochMillis: Long?) {
        context.dataStore.edit { prefs ->
            if ((epochMillis == null) || (epochMillis <= 0L)) {
                prefs.remove(Keys.BACKUP_REMINDER_MUTED_UNTIL)
            } else {
                prefs[Keys.BACKUP_REMINDER_MUTED_UNTIL] = epochMillis
            }
        }
    }

    override suspend fun setEveningWindDownDismissedEpochDay(epochDay: Long?) {
        context.dataStore.edit { prefs ->
            if (epochDay == null) {
                prefs.remove(Keys.EVENING_WIND_DOWN_DISMISSED_DAY)
            } else {
                prefs[Keys.EVENING_WIND_DOWN_DISMISSED_DAY] = epochDay
            }
        }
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
        val QUIET_HOURS_WEEKEND_START = intPreferencesKey("quiet_hours_weekend_start")
        val QUIET_HOURS_WEEKEND_END = intPreferencesKey("quiet_hours_weekend_end")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_START_HOUR = intPreferencesKey("quiet_hours_start_hour")
        val QUIET_HOURS_START_MINUTE = intPreferencesKey("quiet_hours_start_minute")
        val QUIET_HOURS_END_HOUR = intPreferencesKey("quiet_hours_end_hour")
        val QUIET_HOURS_END_MINUTE = intPreferencesKey("quiet_hours_end_minute")
        val DAILY_DIGEST_HOUR = intPreferencesKey("daily_digest_hour")
        val DAILY_DIGEST_MINUTE = intPreferencesKey("daily_digest_minute")
        val LOCATION_REMINDERS_ENABLED = booleanPreferencesKey("location_reminders_enabled")
        val AWAY_RETURN_DATE = longPreferencesKey("away_return_date")
        val AWAY_STARTED_AT = longPreferencesKey("away_started_at")
        val AWAY_MODE_ENABLED = booleanPreferencesKey("away_mode_enabled")
        val HOME_LATITUDE = doublePreferencesKey("home_latitude")
        val HOME_LONGITUDE = doublePreferencesKey("home_longitude")
        val WORK_LATITUDE = doublePreferencesKey("work_latitude")
        val WORK_LONGITUDE = doublePreferencesKey("work_longitude")
        val SYNC_OPT_IN_ENABLED = booleanPreferencesKey("sync_opt_in_enabled")
        val SYNC_CARRIER = stringPreferencesKey("sync_carrier")
        val SYNC_FOLDER_URI = stringPreferencesKey("sync_folder_uri")
        val VERSIONED_BACKUP_FOLDER_URI =
            stringPreferencesKey("versioned_backup_folder_uri")
        val WEBDAV_URL = stringPreferencesKey("webdav_url")
        val WEBDAV_USERNAME = stringPreferencesKey("webdav_username")
        val AUTO_SYNC_INTERVAL = stringPreferencesKey("auto_sync_interval")
        val LAST_G1_SYNC_AT = longPreferencesKey("last_g1_sync_at")
        val LAST_SYNC_ERROR_AT = longPreferencesKey("last_sync_error_at")
        val SYNC_CHECKPOINT = stringPreferencesKey("sync_checkpoint")
        val CALENDAR_SYNC_ENABLED = booleanPreferencesKey("calendar_sync_enabled")
        val CALENDAR_CONFLICT_POLICY = stringPreferencesKey("calendar_conflict_policy")
        val CALENDAR_ID = longPreferencesKey("calendar_id")
        val CALENDAR_READ_IDS = stringSetPreferencesKey("calendar_read_ids")
        val CALENDAR_LAST_SYNC_AT = longPreferencesKey("calendar_last_sync_at")
        val HEALTH_CONNECT_ENABLED = booleanPreferencesKey("health_connect_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val MORE_FAVORITES = stringPreferencesKey("more_favorites")
        val TODAY_SECTION_ORDER = stringPreferencesKey("today_section_order")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val BACKUP_REMINDER_MUTED_UNTIL =
            longPreferencesKey("backup_reminder_muted_until")
        val EVENING_WIND_DOWN_DISMISSED_DAY =
            longPreferencesKey("evening_wind_down_dismissed_day")
    }
}
