package com.example.lifeos.domain.device

import com.example.lifeos.domain.HabitReminderRules
import com.example.lifeos.domain.LocationFallbackRules
import com.example.lifeos.domain.NotificationTriggerCalculator
import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.SyncCarrier
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.scheduleZone
import java.time.ZoneId

/** Cihazın o anki erişim durumu. */
data class DeviceAccessSnapshot(
    val notificationsAllowed: Boolean,
    val exactAlarmsAllowed: Boolean,
    val foregroundLocationAllowed: Boolean,
    val backgroundLocationAllowed: Boolean,
    val bluetoothAllowed: Boolean,
    val calendarAllowed: Boolean,
    val healthAllowed: Boolean,
    val syncFolderUsable: Boolean,
    val versionedFolderUsable: Boolean,
    val hasWebDavPassword: Boolean,
)

enum class DeviceAccess { NOTIFICATIONS, EXACT_ALARM, LOCATION, BLUETOOTH, CALENDAR, HEALTH }

enum class ReconnectTarget { VERSIONED_FOLDER, SYNC_FOLDER, WEBDAV_PASSWORD }

/** [recordCount] erişimi bekleyen kayıt sayısıdır; kayda bağlı olmayan erişimde sıfırdır. */
data class MissingAccess(val access: DeviceAccess, val recordCount: Int = 0)

data class UpcomingAlarm(val task: Task, val triggerMillis: Long)

data class DeviceReadinessReport(
    val missingAccess: List<MissingAccess>,
    val reconnect: List<ReconnectTarget>,
    /** İleri tarihli alarmı olan kayıtlar, yakından uzağa. */
    val alarms: List<UpcomingAlarm>,
    val alarmsAllowed: Boolean,
    /** Bağlamlı hatırlatmalar Ayarlar’da kapalı olduğu için bekleyen kayıt sayısı. */
    val contextRemindersOffCount: Int,
) {
    val isComplete: Boolean
        get() = missingAccess.isEmpty() && reconnect.isEmpty() && contextRemindersOffCount == 0
}

object DeviceReadinessPlanner {
    fun plan(
        tasks: Collection<Task>,
        preferences: UserPreferences,
        access: DeviceAccessSnapshot,
        nowMillis: Long,
        zone: ZoneId,
    ): DeviceReadinessReport {
        val active = tasks.distinctBy(Task::id).filter { !it.isCompleted && !it.isArchived && !it.isInTrash }
        val alarms = active.mapNotNull { task -> nextAlarm(task, nowMillis, zone)?.let { UpcomingAlarm(task, it) } }
            .sortedBy(UpcomingAlarm::triggerMillis)
        val location = active.count { it.hasLocationContextTrigger }
        val wifi = active.count { it.contextTrigger == ContextTriggerType.WIFI }
        val bluetooth = active.count { it.contextTrigger == ContextTriggerType.BLUETOOTH }
        val contextTotal = location + wifi + bluetooth
        val reminderTotal = (alarms.map { it.task.id } + active.filter { it.hasContextTrigger }.map(Task::id))
            .toSet().size

        val missing = buildList {
            if (!access.notificationsAllowed && reminderTotal > 0) {
                add(MissingAccess(DeviceAccess.NOTIFICATIONS, reminderTotal))
            }
            if (!access.exactAlarmsAllowed && alarms.isNotEmpty()) {
                add(MissingAccess(DeviceAccess.EXACT_ALARM, alarms.size))
            }
            val locationWaiting =
                (if (access.foregroundLocationAllowed && access.backgroundLocationAllowed) 0 else location) +
                    (if (access.foregroundLocationAllowed) 0 else wifi)
            if (locationWaiting > 0) add(MissingAccess(DeviceAccess.LOCATION, locationWaiting))
            if (!access.bluetoothAllowed && bluetooth > 0) add(MissingAccess(DeviceAccess.BLUETOOTH, bluetooth))
            if (preferences.calendarSyncEnabled && !access.calendarAllowed) add(MissingAccess(DeviceAccess.CALENDAR))
            if (preferences.healthConnectEnabled && !access.healthAllowed) add(MissingAccess(DeviceAccess.HEALTH))
        }

        val reconnect = buildList {
            if (!preferences.versionedBackupFolderUri.isNullOrBlank() && !access.versionedFolderUsable) {
                add(ReconnectTarget.VERSIONED_FOLDER)
            }
            if (preferences.syncOptInEnabled) {
                when (preferences.syncCarrier) {
                    SyncCarrier.SAF -> if (!preferences.syncFolderUri.isNullOrBlank() && !access.syncFolderUsable) {
                        add(ReconnectTarget.SYNC_FOLDER)
                    }
                    SyncCarrier.WEBDAV -> if (!preferences.webDavUrl.isNullOrBlank() && !access.hasWebDavPassword) {
                        add(ReconnectTarget.WEBDAV_PASSWORD)
                    }
                }
            }
        }

        return DeviceReadinessReport(
            missingAccess = missing,
            reconnect = reconnect,
            alarms = alarms,
            alarmsAllowed = access.notificationsAllowed,
            contextRemindersOffCount = if (preferences.locationRemindersEnabled) 0 else contextTotal,
        )
    }

    /** Alarm zamanlayıcısıyla aynı kurallara göre sıradaki tetik zamanı. */
    private fun nextAlarm(task: Task, nowMillis: Long, zone: ZoneId): Long? {
        if (task.hasLocationContextTrigger) {
            return LocationFallbackRules.triggerMillis(task, zone)?.takeIf { it > nowMillis }
        }
        if (!UndatedInboxRules.canScheduleTimedAlarm(task)) return null
        val date = task.date ?: return null
        return NotificationTriggerCalculator
            .triggers(date, task.notificationTime, task.remindBeforeOffsets, task.scheduleZone())
            .filter { it > nowMillis && !HabitReminderRules.suppressesTimedReminder(task, it) }
            .minOrNull()
    }
}
