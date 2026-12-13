package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.CategoryRepository
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class CreateMaintenanceReminderResult(
    val task: Task,
    val asset: Asset,
)

/**
 * Varlıktan bakım hatırlatması oluşturur: [LifeItemKind.TASK] + [assetId].
 * Yeni kind yok. Varsa [Asset.maintenanceEveryDays] ile tekrarlanır;
 * [Asset.nextMaintenanceAt] bir sonraki aralığa kaydırılır.
 */
class CreateMaintenanceReminderUseCase @Inject constructor(
    private val assetRepository: AssetRepository,
    private val categoryRepository: CategoryRepository,
    private val addTaskUseCase: AddTaskUseCase,
) {
    suspend operator fun invoke(
        assetId: Long,
        today: LocalDate = LocalDate.now(),
    ): CreateMaintenanceReminderResult? {
        val asset = assetRepository.getAssetById(assetId) ?: return null
        if (asset.isArchived) return null

        val categoryId = resolveCategoryId(asset) ?: return null
        val dueDate = asset.nextMaintenanceAt ?: today
        val everyDays = asset.maintenanceEveryDays?.takeIf { it > 0 }
        val repeating = everyDays != null

        val created = addTaskUseCase(
            AddTaskParams(
                title = "${asset.displayName} bakımı",
                description = asset.notes.orEmpty(),
                date = dueDate,
                isRepeating = repeating,
                repeatInterval = everyDays ?: 0,
                repeatType = if (repeating) RepeatType.CUSTOM else RepeatType.NONE,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                categoryId = categoryId,
                kind = LifeItemKind.TASK,
                assetId = asset.id,
            ),
        ).primary

        val currentNext = asset.nextMaintenanceAt
        val advanced = when {
            everyDays != null ->
                asset.copy(nextMaintenanceAt = dueDate.plusDays(everyDays.toLong()))
            currentNext != null && !currentNext.isAfter(today) ->
                // Tek seferlik geçmiş bakım: tarihi temizle ki şerit şişmesin
                asset.copy(nextMaintenanceAt = null)
            else -> asset
        }
        if (advanced != asset) {
            assetRepository.updateAsset(advanced)
        }

        return CreateMaintenanceReminderResult(task = created, asset = advanced)
    }

    private suspend fun resolveCategoryId(asset: Asset): Long? {
        val categories = categoryRepository.getAllCategoriesSync()
        if (categories.isEmpty()) return null
        asset.categoryId?.takeIf { id -> categories.any { it.id == id } }?.let { return it }
        categories.firstOrNull { it.name.equals(HOME_AREA, ignoreCase = true) }?.id
            ?.let { return it }
        return categories.first().id
    }

    private companion object {
        const val HOME_AREA = "Ev"
    }
}
