package com.example.lifeos.domain.model

/**
 * Bugün sekmesi için birleşik günlük brifing modeli.
 */
data class TodayHabitStatus(
    val habit: Task,
    val completionCount: Int,
    val targetPerDay: Int,
    /** Üst üste tamamlanan gün (yargılamayan dil). */
    val streakDays: Int = 0,
    /** Bu hafta günlük hedefi karşılanan gün sayısı. */
    val weekDaysDone: Int = 0,
    /** Haftalık gün hedefi; 0 = kapalı. */
    val targetPerWeek: Int = 0,
    val hasQuickCompletion: Boolean = false,
    val isPaused: Boolean = false,
) {
    val isDoneForToday: Boolean
        get() = !isPaused && completionCount >= targetPerDay.coerceAtLeast(1)

    val needsCompletion: Boolean
        get() = !isPaused && !isDoneForToday

    val hasWeeklyTarget: Boolean
        get() = targetPerWeek > 0

    val isWeekGoalMet: Boolean
        get() = hasWeeklyTarget && weekDaysDone >= targetPerWeek
}

data class TodayHub(
    val overdueTasks: List<Task> = emptyList(),
    val todayTasks: List<Task> = emptyList(),
    val todayEvents: List<Task> = emptyList(),
    /** T1: yalnız başlıkla kaydedilmiş tarihsiz görevler. */
    val undatedInbox: List<Task> = emptyList(),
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
