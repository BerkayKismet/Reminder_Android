package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.CategoryRepository
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/**
 * Fatura / abonelik: tekrarlayan [LifeItemKind.TASK] + Finans alanı.
 * Ayrı SUBSCRIPTION kind'i yok. İsteğe bağlı [assetId] bağlanır.
 */
class CreateBillReminderUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val assetRepository: AssetRepository,
    private val addTaskUseCase: AddTaskUseCase,
) {
    suspend operator fun invoke(
        title: String,
        assetId: Long? = null,
        startDate: LocalDate = LocalDate.now(),
    ): Task? {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return null

        val categoryId = resolveFinanceCategoryId() ?: return null
        val linkedAssetId = assetId?.let { id ->
            assetRepository.getAssetById(id)?.takeUnless { it.isArchived }?.id
        }

        return addTaskUseCase(
            AddTaskParams(
                title = trimmed,
                description = "",
                date = startDate,
                isRepeating = true,
                repeatInterval = 1,
                repeatType = RepeatType.MONTHLY,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                categoryId = categoryId,
                kind = LifeItemKind.TASK,
                assetId = linkedAssetId,
            ),
        ).primary
    }

    private suspend fun resolveFinanceCategoryId(): Long? {
        val categories = categoryRepository.getAllCategoriesSync()
        if (categories.isEmpty()) return null
        categories.firstOrNull { it.name.equals(FINANCE_AREA, ignoreCase = true) }?.id
            ?.let { return it }
        return categories.first().id
    }

    private companion object {
        const val FINANCE_AREA = "Finans"
    }
}
