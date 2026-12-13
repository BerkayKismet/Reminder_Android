package com.example.lifeos.domain.model

/**
 * Bugün sekmesi için birleşik günlük brifing modeli.
 */
data class TodayHabitStatus(
    val habit: Task,
    val completionCount: Int,
    val targetPerDay: Int,
) {
    val isDoneForToday: Boolean
        get() = completionCount >= targetPerDay.coerceAtLeast(1)
}

data class TodayHub(
    val overdueTasks: List<Task> = emptyList(),
    val todayTasks: List<Task> = emptyList(),
    val todayEvents: List<Task> = emptyList(),
    val inboxNotes: List<Task> = emptyList(),
    val habits: List<TodayHabitStatus> = emptyList(),
    val contextReminders: List<Task> = emptyList(),
    /** Tercih edilen iletişim aralığı aşılmış kişiler (ince şerit). */
    val contactDuePeople: List<Person> = emptyList(),
    /** Yaklaşan / gecikmiş bakımlı varlıklar (ince şerit). */
    val maintenanceDueAssets: List<Asset> = emptyList(),
    /** Bugünün günlüğü (NOTE inbox’tan ayrı). */
    val todayJournal: JournalEntry? = null,
    /** Bugünün açık görev/etkinlik tahmini yükü (dakika). */
    val estimatedLoadMinutes: Int = 0,
    val estimatedLoadTaskCount: Int = 0,
)
