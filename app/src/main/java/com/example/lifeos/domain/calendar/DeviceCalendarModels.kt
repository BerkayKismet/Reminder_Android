package com.example.lifeos.domain.calendar

data class DeviceCalendarInfo(
    val id: Long,
    val displayName: String,
    val isWritable: Boolean,
    val accountName: String? = null,
)

data class DeviceCalendarEvent(
    val eventId: Long? = null,
    val title: String,
    val description: String = "",
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val uid: String? = null,
    /** Sağlayıcı last-modified; yoksa null. */
    val lastModifiedEpochMillis: Long? = null,
    val allDay: Boolean = false,
    val timeZoneId: String? = null,
)

object DeviceCalendarUids {
    private const val SUFFIX = "@yasam-isletim-sistemi"

    fun forTask(taskId: Long): String = "task-$taskId$SUFFIX"

    fun taskIdOrNull(uid: String?): Long? {
        if (uid.isNullOrBlank()) return null
        if (!uid.endsWith(SUFFIX)) return null
        val raw = uid.removePrefix("task-").removeSuffix(SUFFIX)
        return raw.toLongOrNull()
    }

    fun isAppOwned(uid: String?): Boolean = taskIdOrNull(uid) != null
}
