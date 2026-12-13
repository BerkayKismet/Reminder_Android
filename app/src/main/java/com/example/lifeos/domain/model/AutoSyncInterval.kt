package com.example.lifeos.domain.model

/**
 * Opt-in periyodik G1 sync aralığı. [OFF] veya gate kapalıyken WorkManager I/O yapmaz.
 */
enum class AutoSyncInterval(val hours: Long) {
    OFF(0),
    EVERY_6_HOURS(6),
    EVERY_12_HOURS(12),
    EVERY_24_HOURS(24),
    ;

    val isEnabled: Boolean
        get() = hours > 0L

    companion object {
        fun fromHours(hours: Long?): AutoSyncInterval =
            entries.firstOrNull { it.hours == hours } ?: OFF

        fun fromStorage(value: String?): AutoSyncInterval =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OFF
    }
}
