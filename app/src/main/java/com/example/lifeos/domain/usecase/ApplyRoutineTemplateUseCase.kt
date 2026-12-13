package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.RoutineTemplate
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

data class ApplyRoutineResult(
    val created: List<Task>,
    val skippedExisting: Int,
)

/**
 * Sabah/akşam rutin şablonundaki öğeleri bugüne uygular.
 * Alışkanlıklar başlıkla yeniden kullanılabilir; görev/not aynı gün tekrar eklenmez.
 */
class ApplyRoutineTemplateUseCase @Inject constructor(
    private val addTaskUseCase: AddTaskUseCase,
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(
        template: RoutineTemplate,
        date: LocalDate = LocalDate.now(),
        fallbackCategoryId: Long? = null,
    ): ApplyRoutineResult {
        val categoryId = resolveCategoryId(template.preferredAreaName, fallbackCategoryId)
            ?: return ApplyRoutineResult(created = emptyList(), skippedExisting = 0)

        val habits = habitRepository.getActiveHabits()
        val dayTasks = taskRepository.getTasksByDateSync(date)
        val notes = taskRepository.getInboxNotes()
        val created = mutableListOf<Task>()
        var skipped = 0

        for (item in template.items) {
            val title = item.title.trim()
            if (title.isEmpty()) continue

            when (item.kind) {
                LifeItemKind.HABIT -> {
                    val exists = habits.any {
                        it.title.equals(title, ignoreCase = true)
                    }
                    if (exists) {
                        skipped++
                        continue
                    }
                }
                LifeItemKind.NOTE -> {
                    val exists = notes.any { it.title.equals(title, ignoreCase = true) }
                    if (exists) {
                        skipped++
                        continue
                    }
                }
                else -> {
                    val exists = dayTasks.any {
                        (it.kind == item.kind) && it.title.equals(title, ignoreCase = true)
                    }
                    if (exists) {
                        skipped++
                        continue
                    }
                }
            }

            val result = addTaskUseCase(
                AddTaskParams(
                    title = title,
                    description = "",
                    date = date,
                    isRepeating = false,
                    repeatInterval = 0,
                    repeatType = RepeatType.NONE,
                    notificationTime = template.defaultNotificationTime,
                    hasNotification = (item.kind != LifeItemKind.NOTE) &&
                        (item.kind != LifeItemKind.HABIT),
                    remindBeforeOffsets = listOf(0),
                    categoryId = categoryId,
                    kind = item.kind,
                    habitTargetPerDay = item.habitTargetPerDay.coerceAtLeast(1),
                ),
            )
            created += result.primary
        }

        return ApplyRoutineResult(created = created, skippedExisting = skipped)
    }

    private suspend fun resolveCategoryId(
        preferredAreaName: String?,
        fallbackCategoryId: Long?,
    ): Long? {
        val categories = categoryRepository.getAllCategoriesSync()
        if (categories.isEmpty()) return null
        preferredAreaName?.let { preferred ->
            categories.firstOrNull {
                it.name.equals(preferred, ignoreCase = true)
            }?.id?.let { return it }
        }
        fallbackCategoryId?.takeIf { id -> categories.any { it.id == id } }?.let { return it }
        return categories.first().id
    }
}
