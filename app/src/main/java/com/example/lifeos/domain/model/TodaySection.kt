package com.example.lifeos.domain.model

/** Sıra varsayılan önceliği verir: önce yapılacaklar, sonra bekleyenler, en sonda özet ve araçlar. */
enum class TodaySection {
    NOW,
    OVERDUE,
    TASKS_AND_EVENTS,
    HABITS,
    DONE,
    EVENING,
    PLANNING,
    CONTEXT_REMINDERS,
    INBOX,
    NOTES,
    CONTACT,
    MAINTENANCE,
    BACKUP,
    SUMMARY,
    TOOLS;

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
