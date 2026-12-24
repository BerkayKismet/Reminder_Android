package com.example.lifeos.domain.model

enum class TodaySection {
    PLANNING,
    NOW,
    BACKUP,
    QUICK_ACTIONS,
    ROUTINES,
    PLACE_OUTING,
    DONE,
    EVENING,
    SUMMARY,
    OVERDUE,
    INBOX,
    CONTACT,
    MAINTENANCE,
    HABITS,
    TASKS_AND_EVENTS,
    NOTEBOOKS,
    NOTES,
    CONTEXT_REMINDERS;

    companion object {
        val defaultOrder: List<TodaySection> = entries

        fun decodeOrder(value: String?): List<TodaySection> {
            val byName = entries.associateBy { it.name }
            return (value.orEmpty().split(',').mapNotNull(byName::get) + defaultOrder).distinct()
        }

        fun encodeOrder(sections: List<TodaySection>): String =
            (sections + defaultOrder).distinct().joinToString(",") { it.name }
    }
}
