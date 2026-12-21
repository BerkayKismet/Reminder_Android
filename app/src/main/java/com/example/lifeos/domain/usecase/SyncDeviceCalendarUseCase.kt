package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.calendar.DeviceCalendarEvent
import com.example.lifeos.domain.calendar.DeviceCalendarGateway
import com.example.lifeos.domain.calendar.DeviceCalendarUids
import com.example.lifeos.domain.model.CalendarConflictPolicy
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.plannedDurationMinutes
import com.example.lifeos.domain.scheduleZone
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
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
        if (!gateway.canRead()) return CalendarSyncResult.PermissionRequired
        return try {
            sync(preferences, anchor, zoneId)
        } catch (_: SecurityException) {
            CalendarSyncResult.PermissionRequired
        }
    }

    private suspend fun sync(
        preferences: UserPreferences,
        anchor: LocalDate,
        zoneId: ZoneId,
    ): CalendarSyncResult {
        val calendars = gateway.listCalendars()
        val readIds = calendars.map { it.id }.filter { it in preferences.calendarReadIds }
        val selectedWriteId = preferences.calendarId?.takeIf { id ->
            calendars.any { it.id == id && it.isWritable }
        }
        val writeId = selectedWriteId?.takeIf { gateway.canWrite() }
        if (readIds.isEmpty() && writeId == null) {
            return if (selectedWriteId != null) CalendarSyncResult.PermissionRequired
            else CalendarSyncResult.NoCalendar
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

        val remoteByCalendar = readIds.associateWith { id ->
            gateway.queryEvents(id, fromMillis, toMillis)
        }
        val existingByUid = remoteByCalendar[writeId].orEmpty().associateBy { it.uid }

        var pushed = 0
        var updated = 0
        if (writeId != null) for (task in localTasks) {
            val uid = DeviceCalendarUids.forTask(task.id)
            val existing = existingByUid[uid] ?: gateway.findByUid(writeId, uid)
            val shouldPush = when (preferences.calendarConflictPolicy) {
                CalendarConflictPolicy.LAST_WRITE -> {
                    val remoteModified = existing?.lastModifiedEpochMillis
                    remoteModified == null || task.createdAt >= remoteModified
                }
                CalendarConflictPolicy.CALENDAR_PRIMARY -> existing == null
            }
            if (!shouldPush) continue
            val date = task.date ?: continue
            val eventDays = task.allDayEventDays?.takeIf { task.kind == LifeItemKind.EVENT && it > 0 }
            val start = if (eventDays != null) {
                date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            } else {
                val time = task.planTime.takeIf { task.kind == LifeItemKind.EVENT } ?: task.notificationTime
                date.atTime(time).atZone(task.scheduleZone(zoneId)).toInstant().toEpochMilli()
            }
            val end = if (eventDays != null) {
                date.plusDays(eventDays.toLong()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            } else {
                val minutes = if (task.kind == LifeItemKind.EVENT) task.plannedDurationMinutes()
                    else task.estimatedMinutes?.takeIf { it > 0 } ?: DEFAULT_DURATION_MINUTES
                start + minutes * 60_000L
            }
            gateway.upsertEvent(
                calendarId = writeId,
                event = DeviceCalendarEvent(
                    eventId = existing?.eventId,
                    title = task.title,
                    description = task.description,
                    startEpochMillis = start,
                    endEpochMillis = end,
                    uid = uid,
                    allDay = eventDays != null,
                    timeZoneId = task.scheduleZone(zoneId).id,
                ),
            )
            pushed += 1
        }

        var pulled = 0
        val defaultCategoryId = preferences.defaultCategoryId
            ?: categoryRepository.getAllCategoriesSync().firstOrNull()?.id
            ?: return CalendarSyncResult.Success(pushed = pushed, pulled = 0, updated = 0)

        val knownTasks = localTasks.toMutableList()
        remoteByCalendar.flatMap { (id, events) -> events.map { id to it } }.forEach { (id, event) ->
            val eventZone = if (event.allDay) ZoneOffset.UTC else zoneId
            val start = LocalDateTime.ofInstant(Instant.ofEpochMilli(event.startEpochMillis), eventZone)
            val eventDays = if (event.allDay) {
                ChronoUnit.DAYS.between(
                    start.toLocalDate(), Instant.ofEpochMilli(event.endEpochMillis).atZone(eventZone).toLocalDate(),
                ).coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
            } else null
            val durationMinutes = ((event.endEpochMillis - event.startEpochMillis) / 60_000L)
                .coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
            val ownedTaskId = DeviceCalendarUids.taskIdOrNull(event.uid)
            if (ownedTaskId != null) {
                if (id != preferences.calendarId ||
                    preferences.calendarConflictPolicy != CalendarConflictPolicy.CALENDAR_PRIMARY
                ) {
                    return@forEach
                }
                val local = taskRepository.getTaskById(ownedTaskId) ?: return@forEach
                val remoteModified = event.lastModifiedEpochMillis ?: 0L
                if (remoteModified > 0L && remoteModified < local.createdAt) return@forEach
                val localZone = if (event.allDay) ZoneOffset.UTC else local.scheduleZone(zoneId)
                val ownedStart = Instant.ofEpochMilli(event.startEpochMillis).atZone(localZone).toLocalDateTime()
                val storedStart = local.date?.atTime(local.planTime ?: local.notificationTime)
                val wallStart = storedStart?.takeIf {
                    !event.allDay && it.atZone(localZone).toInstant().toEpochMilli() == event.startEpochMillis
                } ?: ownedStart
                val patched = local.copy(
                    title = event.title.ifBlank { local.title },
                    description = event.description.ifBlank { local.description },
                    date = wallStart.toLocalDate(),
                    notificationTime = if (event.allDay || local.planTime != null) {
                        local.notificationTime
                    } else {
                        wallStart.toLocalTime()
                    },
                    planTime = wallStart.toLocalTime().takeUnless { event.allDay },
                    scheduleZoneId = local.scheduleZoneId.takeUnless { event.allDay },
                    allDayEventDays = eventDays,
                    estimatedMinutes = durationMinutes.takeUnless { event.allDay },
                    kind = LifeItemKind.EVENT,
                )
                if (patched != local) {
                    taskRepository.updateTask(patched)
                    updated += 1
                }
                return@forEach
            }

            val date = start.toLocalDate()
            val time = start.toLocalTime()
            val title = event.title.trim()
            if (title.isEmpty()) return@forEach
            val duplicate = knownTasks.any {
                it.title.equals(title, ignoreCase = true) &&
                    it.date == date &&
                    if (event.allDay) {
                        it.allDayEventDays == eventDays
                    } else {
                        val localTime = it.planTime.takeIf { _ -> it.kind == LifeItemKind.EVENT } ?: it.notificationTime
                        it.allDayEventDays == null && localTime.hour == time.hour && localTime.minute == time.minute
                    }
            }
            if (duplicate) return@forEach
            knownTasks += taskRepository.insertTask(
                Task(
                    title = title,
                    description = event.description,
                    date = date,
                    notificationTime = time,
                    hasNotification = !event.allDay,
                    planTime = time.takeUnless { event.allDay },
                    allDayEventDays = eventDays,
                    categoryId = defaultCategoryId,
                    kind = LifeItemKind.EVENT,
                    estimatedMinutes = durationMinutes.takeUnless { event.allDay },
                ),
            )
            pulled += 1
        }

        userPreferencesRepository.setCalendarLastSyncAt(System.currentTimeMillis())
        return CalendarSyncResult.Success(pushed = pushed, pulled = pulled, updated = updated)
    }

    private fun Task.isEligibleForCalendarSync(): Boolean {
        if (isArchived || isCompleted || isInTrash) return false
        return kind == LifeItemKind.EVENT ||
            (kind == LifeItemKind.TASK && hasNotification)
    }

    companion object {
        private const val LOOKBACK_DAYS = 7L
        private const val LOOKAHEAD_DAYS = 30L
        private const val DEFAULT_DURATION_MINUTES = 60
    }
}
