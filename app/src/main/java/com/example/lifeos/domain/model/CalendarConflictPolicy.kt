package com.example.lifeos.domain.model

/**
 * Cihaz takvimi (CalendarContract) çakışma politikası (Faz I).
 */
enum class CalendarConflictPolicy {
    /** Yerel ve uzak arasında daha yeni olan kazanır; bilinmeyen uzak mtime’da yerel push öncelikli. */
    LAST_WRITE,
    /** Eşleşen olaylarda cihaz takvimi birincil; yalnızca yerel-only kayıtlar push edilir. */
    CALENDAR_PRIMARY,
    ;

    companion object {
        fun fromStorage(value: String?): CalendarConflictPolicy =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LAST_WRITE
    }
}
