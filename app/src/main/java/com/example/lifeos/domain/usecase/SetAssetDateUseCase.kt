package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/** [task] null ise tarih kaldırılmıştır. [removedIds] alarmı kapatılacak eski kayıtlardır. */
data class AssetDateResult(val task: Task?, val removedIds: List<Long>)

/**
 * İade, garanti ve yenileme tarihlerini varlığa bağlı hatırlatma görevi olarak yazar.
 * Tarih değişince aynı görev güncellenir; eski alarmları iptal etmek çağıranın işidir.
 */
class SetAssetDateUseCase @Inject constructor(
    private val assetRepository: AssetRepository,
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val addTaskUseCase: AddTaskUseCase,
) {
    suspend operator fun invoke(
        assetId: Long,
        kind: AssetDateKind,
        date: LocalDate?,
        daysBefore: Collection<Int> = emptyList(),
    ): AssetDateResult? = taskRepository.withTaskTransaction {
        val asset = assetRepository.getAssetById(assetId)?.takeUnless { it.isArchived }
            ?: return@withTaskTransaction null
        val existing = taskRepository.getTasksByAssetId(assetId)
            .filter { it.assetDateKind == kind && !it.isInTrash && !it.isArchived }

        if (date == null) {
            existing.forEach { taskRepository.deleteTask(it) }
            return@withTaskTransaction AssetDateResult(task = null, removedIds = existing.map(Task::id))
        }
        val purchased = asset.purchaseDate
        if (kind != AssetDateKind.RENEWAL && purchased != null && date.isBefore(purchased)) {
            return@withTaskTransaction null
        }

        val offsets = ReminderOffsets.normalize(daysBefore.map { it * MINUTES_PER_DAY })
        val current = existing.firstOrNull()
        val extras = existing.drop(1)
        val saved = if (current != null) {
            current.copy(
                date = date,
                isCompleted = false,
                hasNotification = true,
                remindBeforeOffsets = offsets,
            ).also { taskRepository.updateTask(it) }
        } else {
            create(asset, kind, date, offsets) ?: return@withTaskTransaction null
        }
        extras.forEach { taskRepository.deleteTask(it) }
        AssetDateResult(task = saved, removedIds = extras.map(Task::id))
    }

    private suspend fun create(
        asset: Asset,
        kind: AssetDateKind,
        date: LocalDate,
        offsets: List<Int>,
    ): Task? {
        val categories = categoryRepository.getAllCategoriesSync()
        val category = categories.firstOrNull { it.id == asset.categoryId }
            ?: categories.firstOrNull { it.name.equals(HOME_AREA, ignoreCase = true) }
            ?: categories.firstOrNull()
            ?: return null
        val suffix = when (kind) {
            AssetDateKind.RETURN -> "iade süresi sonu"
            AssetDateKind.WARRANTY -> "garanti sonu"
            AssetDateKind.RENEWAL -> "yenileme"
            AssetDateKind.MAINTENANCE -> return null // UpdateAssetMaintenanceUseCase yazar.
        }
        return addTaskUseCase(
            AddTaskParams(
                title = "${asset.displayName} · $suffix",
                description = "",
                date = date,
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.NONE,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = true,
                remindBeforeOffsets = offsets,
                categoryId = category.id,
                kind = LifeItemKind.REMINDER,
                assetId = asset.id,
                assetDateKind = kind,
            ),
        ).primary
    }

    private companion object {
        const val HOME_AREA = "Ev"
        const val MINUTES_PER_DAY = 24 * 60
    }
}
