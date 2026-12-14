package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.calendar.DeviceCalendarEvent
import com.example.lifeos.domain.calendar.DeviceCalendarGateway
import com.example.lifeos.domain.calendar.DeviceCalendarUids
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

sealed interface CalendarSyncResult {
    data object Disabled : CalendarSyncResult
    data object PermissionRequired : CalendarSyncResult
    data object NoCalendar : CalendarSyncResult
    data class Success(
        val pushed: Int,
        val pulled: Int,
        val updated: Int,
    ) : CalendarSyncResult
}

/**
 * Opt-in cihaz takvimi senkronu. Kapalıyken gateway’e dokunmaz.
 */
class SyncDeviceCalendarUseCase @Inject constructor(
    private val gateway: DeviceCalendarGateway,
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) {
    suspend operator fun invoke(
        anchor: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): CalendarSyncResult {
        val preferences = userPreferencesRepository.preferencesFlow.first()
        if (!preferences.calendarSyncEnabled) return CalendarSyncResult.Disabled
        if (!gateway.hasPermission()) return CalendarSyncResult.PermissionRequired

        val calendars = gateway.listCalendars()
        val calendarId = preferences.calendarId
            ?.takeIf { id -> calendars.any { it.id == id } }
            ?: calendars.firstOrNull { it.isPrimary }?.id
            ?: calendars.firstOrNull()?.id
            ?: return CalendarSyncResult.NoCalendar

        if ((preferences.calendarId == null) || (preferences.calendarId != calendarId)) {
            userPreferencesRepository.setCalendarId(calendarId)
        }

        val from = anchor.minusDays(LOOKBACK_DAYS)
        val to = anchor.plusDays(LOOKAHEAD_DAYS)
        val fromMillis = from.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val toMillis = to.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1

        val localTasks = taskRepository.getAllTasks()
            .filter { task ->
                val date = task.date ?: return@filter false
                task.isEligibleForCalendarSync() &&
                    !date.isBefore(from) &&
                    !date.isAfter(to)
            }

        val remote = gateway.queryEvents(calendarId, fromMillis, toMillis)
        val remoteByUid = remote.mapNotNull { event ->
            val uid = event.uid?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            uid to event
        }.toMap()

        var pushed = 0
        var updated = 0

        localTasks.forEach { task ->
            val uid = DeviceCalendarUids.forTask(task.id)
            val existing = remoteByUid[uid] ?: gateway.findByUid(calendarId, uid)
            val shouldPush = when (preferences.calendarConflictPolicy) {
                CalendarConflictPolicy.LAST_WRITE -> {
                    val remoteModified = existing?.lastModifiedEpochMillis
                    remoteModified == null || task.createdAt >= remoteModified
                }
                CalendarConflictPolicy.CALENDAR_PRIMARY -> existing == null
            }
            if (!shouldPush) return@forEach
            val date = task.date ?: return@forEach
            val start = LocalDateTime.of(date, task.notificationTime)
                .atZone(zoneId).toInstant().toEpochMilli()
            val minutes = task.estimatedMinutes?.takeIf { it > 0 } ?: DEFAULT_DURATION_MINUTES
            val end = start + minutes * 60_000L
            gateway.upsertEvent(
                calendarId = calendarId,
                event = DeviceCalendarEvent(
                    eventId = existing?.eventId,
                    title = task.title,
                    description = task.description,
                    startEpochMillis = start,
                    endEpochMillis = end,
                    uid = uid,
                ),
            )
            pushed += 1
        }

        var pulled = 0
        val defaultCategoryId = preferences.defaultCategoryId
            ?: categoryRepository.getAllCategoriesSync().firstOrNull()?.id
            ?: return CalendarSyncResult.Success(pushed = pushed, pulled = 0, updated = 0)

        remote.forEach { event ->
            val ownedTaskId = DeviceCalendarUids.taskIdOrNull(event.uid)
            if (ownedTaskId != null) {
                if (preferences.calendarConflictPolicy != CalendarConflictPolicy.CALENDAR_PRIMARY) {
                    return@forEach
                }
                val local = taskRepository.getTaskById(ownedTaskId) ?: return@forEach
                val remoteModified = event.lastModifiedEpochMillis ?: 0L
                if (remoteModified > 0L && remoteModified < local.createdAt) return@forEach
                val start = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(event.startEpochMillis),
                    zoneId,
                )
                val patched = local.copy(
                    title = event.title.ifBlank { local.title },
                    description = event.description.ifBlank { local.description },
                    date = start.toLocalDate(),
                    notificationTime = start.toLocalTime(),
                    kind = LifeItemKind.EVENT,
                )
                if (patched != local) {
                    taskRepository.updateTask(patched)
                    updated += 1
                }
                return@forEach
            }

            val start = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(event.startEpochMillis),
                zoneId,
            )
            val date = start.toLocalDate()
            val time = start.toLocalTime()
            val title = event.title.trim()
            if (title.isEmpty()) return@forEach
            val duplicate = localTasks.any {
                it.title.equals(title, ignoreCase = true) &&
                    it.date == date &&
                    it.notificationTime.hour == time.hour &&
                    it.notificationTime.minute == time.minute
            }
            if (duplicate) return@forEach
            val durationMinutes = ((event.endEpochMillis - event.startEpochMillis) / 60_000L)
                .toInt()
                .coerceIn(15, 8 * 60)
            taskRepository.insertTask(
                Task(
                    title = title,
                    description = event.description,
                    date = date,
                    notificationTime = time,
                    hasNotification = true,
                    categoryId = defaultCategoryId,
                    kind = LifeItemKind.EVENT,
                    estimatedMinutes = durationMinutes,
                ),
            )
            pulled += 1
        }

        userPreferencesRepository.setCalendarLastSyncAt(System.currentTimeMillis())
        return CalendarSyncResult.Success(pushed = pushed, pulled = pulled, updated = updated)
    }

    private fun Task.isEligibleForCalendarSync(): Boolean {
        if (isArchived || isCompleted) return false
        return kind == LifeItemKind.EVENT ||
            (kind == LifeItemKind.TASK && hasNotification)
    }

    companion object {
        private const val LOOKBACK_DAYS = 7L
        private const val LOOKAHEAD_DAYS = 30L
        private const val DEFAULT_DURATION_MINUTES = 60
    }
}
