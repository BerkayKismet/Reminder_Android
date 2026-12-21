package com.example.lifeos.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.lifeos.domain.calendar.DeviceCalendarEvent
import com.example.lifeos.domain.calendar.DeviceCalendarGateway
import com.example.lifeos.domain.calendar.DeviceCalendarInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarContractDeviceCalendarGateway @Inject constructor(
    @ApplicationContext private val context: Context,
) : DeviceCalendarGateway {

    override fun canRead(): Boolean = hasPermission(Manifest.permission.READ_CALENDAR)

    override fun canWrite(): Boolean = hasPermission(Manifest.permission.WRITE_CALENDAR)

    override suspend fun listCalendars(): List<DeviceCalendarInfo> = withContext(Dispatchers.IO) {
        if (!canRead()) throw SecurityException()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
        )
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            "${CalendarContract.Calendars.VISIBLE} = 1",
            null,
            null,
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            val accountIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
            val accessIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL)
            buildList {
                while (cursor.moveToNext()) {
                    val access = cursor.getInt(accessIdx)
                    if (access < CalendarContract.Calendars.CAL_ACCESS_READ) continue
                    val id = cursor.getLong(idIdx)
                    val name = cursor.getString(nameIdx)?.trim().orEmpty().ifEmpty { "Takvim $id" }
                    add(
                        DeviceCalendarInfo(
                            id = id,
                            displayName = name,
                            isWritable = access >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR,
                            accountName = cursor.getString(accountIdx)?.takeIf { it.isNotBlank() },
                        ),
                    )
                }
            }
        }.orEmpty()
    }

    override suspend fun findByUid(calendarId: Long, uid: String): DeviceCalendarEvent? =
        withContext(Dispatchers.IO) {
            if (!canRead()) throw SecurityException()
            val projection = EVENT_PROJECTION
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.UID_2445} = ?",
                arrayOf(calendarId.toString(), uid),
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                cursor.toEvent()
            }
        }

    override suspend fun upsertEvent(calendarId: Long, event: DeviceCalendarEvent): Long =
        withContext(Dispatchers.IO) {
            if (!canWrite()) throw SecurityException()
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, event.title)
                put(CalendarContract.Events.DESCRIPTION, event.description)
                put(CalendarContract.Events.DTSTART, event.startEpochMillis)
                put(CalendarContract.Events.DTEND, event.endEpochMillis)
                put(CalendarContract.Events.ALL_DAY, if (event.allDay) 1 else 0)
                put(
                    CalendarContract.Events.EVENT_TIMEZONE,
                    if (event.allDay) "UTC" else event.timeZoneId ?: TimeZone.getDefault().id,
                )
                event.uid?.let { put(CalendarContract.Events.UID_2445, it) }
            }
            val existingId = event.eventId
                ?: event.uid?.let { findByUid(calendarId, it)?.eventId }
            if (existingId != null) {
                val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingId)
                context.contentResolver.update(uri, values, null, null)
                existingId
            } else {
                val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                    ?: error("Takvim olayı yazılamadı")
                ContentUris.parseId(uri)
            }
        }

    override suspend fun queryEvents(
        calendarId: Long,
        fromEpochMillis: Long,
        toEpochMillis: Long,
    ): List<DeviceCalendarEvent> = withContext(Dispatchers.IO) {
        if (!canRead()) throw SecurityException()
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            EVENT_PROJECTION,
            "${CalendarContract.Events.CALENDAR_ID} = ? AND " +
                "${CalendarContract.Events.DELETED} != 1 AND " +
                "${CalendarContract.Events.DTSTART} <= ? AND " +
                "${CalendarContract.Events.DTEND} >= ?",
            arrayOf(
                calendarId.toString(),
                toEpochMillis.toString(),
                fromEpochMillis.toString(),
            ),
            "${CalendarContract.Events.DTSTART} ASC",
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.toEvent())
                }
            }
        }.orEmpty()
    }

    private fun android.database.Cursor.toEvent(): DeviceCalendarEvent {
        val idIdx = getColumnIndexOrThrow(CalendarContract.Events._ID)
        val titleIdx = getColumnIndexOrThrow(CalendarContract.Events.TITLE)
        val descIdx = getColumnIndexOrThrow(CalendarContract.Events.DESCRIPTION)
        val startIdx = getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
        val endIdx = getColumnIndexOrThrow(CalendarContract.Events.DTEND)
        val uidIdx = getColumnIndex(CalendarContract.Events.UID_2445)
        val dirtyIdx = getColumnIndex(CalendarContract.Events.DIRTY)
        val title = getString(titleIdx)?.trim().orEmpty()
        val description = if (isNull(descIdx)) "" else getString(descIdx).orEmpty()
        val uid = if ((uidIdx >= 0) && !isNull(uidIdx)) getString(uidIdx) else null
        val lastModified = if ((dirtyIdx >= 0) && !isNull(dirtyIdx) && (getInt(dirtyIdx) != 0)) {
            System.currentTimeMillis()
        } else {
            null
        }
        val allDay = getInt(getColumnIndexOrThrow(CalendarContract.Events.ALL_DAY)) != 0
        val start = getLong(startIdx)
        val defaultDuration = if (allDay) 86_400_000L else 3_600_000L
        return DeviceCalendarEvent(
            eventId = getLong(idIdx),
            title = title,
            description = description,
            startEpochMillis = start,
            endEpochMillis = getLong(endIdx).takeIf { !isNull(endIdx) && it > start } ?: (start + defaultDuration),
            allDay = allDay,
            uid = uid,
            lastModifiedEpochMillis = lastModified,
        )
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        private val EVENT_PROJECTION = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.UID_2445,
            CalendarContract.Events.DIRTY,
        )
    }
}
