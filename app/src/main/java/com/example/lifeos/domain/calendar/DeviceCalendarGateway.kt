package com.example.lifeos.domain.calendar

/**
 * Cihaz takvimi kapısı. Android [CalendarContract] data katmanında uygulanır;
 * domain framework görmez. Opt-in kapalıyken UseCase çağırmaz.
 */
interface DeviceCalendarGateway {
    fun canRead(): Boolean
    fun canWrite(): Boolean
    suspend fun listCalendars(): List<DeviceCalendarInfo>
    suspend fun findByUid(calendarId: Long, uid: String): DeviceCalendarEvent?
    suspend fun upsertEvent(calendarId: Long, event: DeviceCalendarEvent): Long
    suspend fun queryEvents(
        calendarId: Long,
        fromEpochMillis: Long,
        toEpochMillis: Long,
    ): List<DeviceCalendarEvent>
}
