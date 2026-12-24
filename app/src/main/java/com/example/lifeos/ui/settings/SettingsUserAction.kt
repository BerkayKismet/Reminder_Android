package com.example.lifeos.ui.settings

import com.example.lifeos.domain.model.AutoSyncInterval
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.MoreTool
import com.example.lifeos.domain.model.TodaySection
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.ThemeMode
import java.time.LocalDate
import java.time.LocalTime

sealed interface SettingsUserAction {
    data class SetThemeMode(val mode: ThemeMode) : SettingsUserAction
    data class SetUseDynamicColor(val enabled: Boolean) : SettingsUserAction
    data class SetDefaultNotificationTime(val time: LocalTime) : SettingsUserAction
    data class SetDefaultRemindBeforeMinutes(val minutes: Int) : SettingsUserAction
    data class SetDefaultCategoryId(val categoryId: Long?) : SettingsUserAction
    data class SetSnoozeMinutes(val minutes: Int) : SettingsUserAction
    data class SetAppLockEnabled(val enabled: Boolean) : SettingsUserAction
    data class SetSyncOptInEnabled(val enabled: Boolean) : SettingsUserAction
    data class SetSyncCarrier(val carrier: SyncCarrier) : SettingsUserAction
    data class SetSyncFolderUri(val uri: String?) : SettingsUserAction
    data class SetWebDavUrl(val url: String?) : SettingsUserAction
    data class SetWebDavUsername(val username: String?) : SettingsUserAction
    data class SaveWebDavPassword(val password: String) : SettingsUserAction
    data object ClearWebDavPassword : SettingsUserAction
    data class SetAutoSyncInterval(val interval: AutoSyncInterval) : SettingsUserAction
    data class SaveAutoSyncPassphrase(val passphrase: String) : SettingsUserAction
    data object ClearAutoSyncPassphrase : SettingsUserAction
    data class SyncPushEncrypted(val passphrase: String) : SettingsUserAction
    data class SyncPullEncrypted(val passphrase: String) : SettingsUserAction
    data object ConfirmSyncPull : SettingsUserAction
    data object CancelSyncPullPreview : SettingsUserAction
    /** S8: hedef erişimini yeniden kontrol et (onarım sonrası). */
    data object CheckSyncConnection : SettingsUserAction
    data class SetQuietHoursEnabled(val enabled: Boolean) : SettingsUserAction
    data class SetQuietHoursStart(val time: LocalTime, val weekend: Boolean = false) : SettingsUserAction
    data class SetQuietHoursEnd(val time: LocalTime, val weekend: Boolean = false) : SettingsUserAction
    data class SetDailyDigestEnabled(val enabled: Boolean) : SettingsUserAction
    data class SetDailyDigestTime(val time: LocalTime) : SettingsUserAction
    data class SetDailyDigestCategorySelected(val categoryId: Long, val selected: Boolean) : SettingsUserAction
    data class SetLocationRemindersEnabled(val enabled: Boolean) : SettingsUserAction
    data class SetAwayReturnDate(val date: LocalDate?) : SettingsUserAction
    data class SetAwayModeEnabled(val enabled: Boolean) : SettingsUserAction
    data class SaveHomeLocation(
        val latitude: Double? = null,
        val longitude: Double? = null,
    ) : SettingsUserAction
    data class SaveWorkLocation(
        val latitude: Double? = null,
        val longitude: Double? = null,
    ) : SettingsUserAction
    data object ClearHomeLocation : SettingsUserAction
    data object ClearWorkLocation : SettingsUserAction
    data class SetCalendarSyncEnabled(val enabled: Boolean) : SettingsUserAction
    data class SetCalendarConflictPolicy(
        val policy: CalendarConflictPolicy,
    ) : SettingsUserAction
    data object LoadCalendarSources : SettingsUserAction
    data class SaveCalendarSources(val readIds: Set<Long>, val writeId: Long?) : SettingsUserAction
    data object SyncDeviceCalendarNow : SettingsUserAction
    data class SetHealthConnectEnabled(val enabled: Boolean) : SettingsUserAction
    data class SetOnboardingCompleted(val completed: Boolean) : SettingsUserAction
    data class SetMoreFavorites(val tools: List<MoreTool>) : SettingsUserAction
    data class SetTodaySectionOrder(
        val sections: List<TodaySection>,
        val onSaved: (Boolean) -> Unit,
    ) : SettingsUserAction
    /** Bugün yedek nagsini [days] gün gizle (3 = ertele, 30 = sustur). */
    data class MuteBackupReminder(val days: Long) : SettingsUserAction
    data class DismissEveningWindDown(val epochDay: Long) : SettingsUserAction
}
