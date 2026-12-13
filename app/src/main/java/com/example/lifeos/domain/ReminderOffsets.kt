package com.example.lifeos.domain

/**
 * Shared reminder-before options and normalization for task notifications.
 */
object ReminderOffsets {
    val OPTIONS: List<Int> = listOf(0, 5, 15, 30, 60)

    /** Upper bound of distinct offsets we schedule/cancel per task. */
    val MAX_COUNT: Int = OPTIONS.size

    fun normalize(offsets: Collection<Int>): List<Int> {
        val cleaned = offsets.asSequence()
            .map { it.coerceAtLeast(0) }
            .distinct()
            .sorted()
            .take(MAX_COUNT)
            .toList()
        return cleaned.ifEmpty { listOf(0) }
    }

    fun fromLegacyMinutes(minutes: Int): List<Int> = normalize(listOf(minutes))
}
