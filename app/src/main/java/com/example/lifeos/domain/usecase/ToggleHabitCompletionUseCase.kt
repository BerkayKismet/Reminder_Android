package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

/**
 * Alışkanlığı bugün için tamamla / geri al.
 * Görev `isCompleted` alanına dokunmaz; habit_logs kaydı yazar veya siler.
 */
data class ToggleHabitCompletionResult(
    val habit: Task?,
    /** Toggle sonrası ilgili gün için tamamlanma kaydı var mı. */
    val isDoneForDate: Boolean = false,
)

class ToggleHabitCompletionUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
) {
    suspend operator fun invoke(
        habitId: Long,
        date: LocalDate = LocalDate.now(),
    ): ToggleHabitCompletionResult {
        val habit = taskRepository.getTaskById(habitId)
            ?: return ToggleHabitCompletionResult(habit = null)
        if ((habit.kind != LifeItemKind.HABIT) || habit.isArchived) {
            return ToggleHabitCompletionResult(habit = habit, isDoneForDate = false)
        }

        val existing = habitRepository.getCompletion(habitId, date)
        val isDoneForDate = if (existing != null) {
            habitRepository.deleteCompletion(habitId, date)
            false
        } else {
            habitRepository.upsertCompletion(
                HabitCompletion(
                    habitId = habitId,
                    date = date,
                    count = habit.habitTargetPerDay.coerceAtLeast(1),
                ),
            )
            true
        }
        return ToggleHabitCompletionResult(habit = habit, isDoneForDate = isDoneForDate)
    }
}
