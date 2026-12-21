package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences

data class FocusQuietHoursNote(
    val quietHoursActive: Boolean,
)

/**
 * Odak oturumu kuralları: hangi öğede odak açılır ve çalışma süresi nasıl seçilir.
 * Döngü (mola / tur) için [FocusCycleRules]. Sessiz saatler bildirim kanalını zaten erteler.
 */
object FocusSessionRules {
    val PRESET_MINUTES: List<Int> = listOf(15, 25, 45, 60)
    const val DEFAULT_MINUTES: Int = 25

    fun canFocus(task: Task?): Boolean {
        if (task == null) return false
        if (task.isArchived || task.isCompleted) return false
        return task.kind == LifeItemKind.TASK ||
            task.kind == LifeItemKind.EVENT ||
            task.kind == LifeItemKind.HABIT
    }

    fun resolveDurationMinutes(requested: Int?, task: Task?): Int {
        val fromRequest = requested?.takeIf { it > 0 }
        val fromEstimate = task?.estimatedMinutes?.takeIf { it > 0 }
        return (fromRequest ?: fromEstimate ?: DEFAULT_MINUTES).coerceIn(1, 180)
    }

    fun quietHoursNote(
        preferences: UserPreferences,
        nowMillis: Long,
    ): FocusQuietHoursNote {
        val active = QuietHoursCalculator.deferIfNeeded(nowMillis, preferences) > nowMillis
        return FocusQuietHoursNote(quietHoursActive = active)
    }
}
