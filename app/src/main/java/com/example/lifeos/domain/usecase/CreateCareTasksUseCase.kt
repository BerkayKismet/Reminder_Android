package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.CareTemplate
import com.example.lifeos.domain.CareTemplates
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/** Seçilen şablonların işlerini ortak listede tek işlemde açar. */
class CreateCareTasksUseCase @Inject constructor(
    private val assetRepository: AssetRepository,
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val sharedListRepository: SharedListRepository,
    private val createSharedList: CreateSharedListUseCase,
    private val addTaskUseCase: AddTaskUseCase,
) {
    /**
     * [sharedListId] boşsa [newListName] adlı liste oluşturulur. Varlıkta aynı başlıklı açık iş varsa atlanır.
     * Varlık, liste veya kategori kullanılamıyorsa hiçbir şey yazmadan null döner.
     */
    suspend operator fun invoke(
        assetId: Long,
        templates: List<CareTemplate>,
        sharedListId: Long?,
        newListName: String,
        today: LocalDate = LocalDate.now(),
    ): List<Task>? = taskRepository.withTaskTransaction {
        val asset = assetRepository.getAssetById(assetId)?.takeUnless { it.isArchived }
            ?: return@withTaskTransaction null
        val allowed = CareTemplates.forType(asset.assetType).map(CareTemplate::title).toSet()
        if (templates.isEmpty() || templates.any { it.title !in allowed || it.everyDays !in 1..MAX_DAYS }) {
            return@withTaskTransaction null
        }
        val open = taskRepository.getTasksByAssetId(assetId)
            .filter { !it.isCompleted && !it.isArchived && !it.isInTrash }
            .map(Task::title).toSet()
        val missing = templates.distinctBy(CareTemplate::title)
            .filter { CareTemplates.taskTitle(asset.displayName, it) !in open }
        if (missing.isEmpty()) return@withTaskTransaction emptyList()

        val categories = categoryRepository.getAllCategoriesSync()
        val category = categories.firstOrNull { it.id == asset.categoryId }
            ?: categories.firstOrNull { it.name.equals(HOME_AREA, ignoreCase = true) }
            ?: categories.firstOrNull()
            ?: return@withTaskTransaction null
        val list = if (sharedListId == null) {
            createSharedList(newListName)
        } else {
            sharedListRepository.getSharedListById(sharedListId)?.takeUnless { it.isArchived }
        } ?: return@withTaskTransaction null

        missing.map { template ->
            addTaskUseCase(
                AddTaskParams(
                    title = CareTemplates.taskTitle(asset.displayName, template),
                    description = "",
                    date = today,
                    isRepeating = true,
                    repeatInterval = template.everyDays,
                    repeatType = RepeatType.AFTER_COMPLETION,
                    notificationTime = LocalTime.of(9, 0),
                    hasNotification = true,
                    remindBeforeOffsets = listOf(0),
                    categoryId = category.id,
                    kind = LifeItemKind.TASK,
                    assetId = asset.id,
                    sharedListId = list.id,
                ),
            ).primary
        }
    }

    private companion object {
        const val HOME_AREA = "Ev"
        const val MAX_DAYS = 3650
    }
}
