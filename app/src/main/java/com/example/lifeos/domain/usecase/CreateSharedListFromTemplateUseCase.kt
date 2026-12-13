package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.SharedListTemplates
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListTemplate
import com.example.lifeos.domain.repository.CategoryRepository
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class CreateSharedListFromTemplateParams(
    val displayName: String,
    val template: SharedListTemplate = SharedListTemplate.NONE,
    /** Şablon madde başlıkları (UI string çözümlemesi ViewModel’de). Boşsa domain varsayılanı. */
    val itemTitles: List<String> = emptyList(),
    val categoryId: Long? = null,
)

data class CreateSharedListFromTemplateResult(
    val list: SharedList,
    val createdItemCount: Int,
)

class CreateSharedListFromTemplateUseCase @Inject constructor(
    private val createSharedList: CreateSharedListUseCase,
    private val addTask: AddTaskUseCase,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(
        params: CreateSharedListFromTemplateParams,
    ): CreateSharedListFromTemplateResult? {
        val list = createSharedList(params.displayName) ?: return null
        val titles = params.itemTitles
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { SharedListTemplates.defaultTurkishTitles(params.template) }
        if (titles.isEmpty()) {
            return CreateSharedListFromTemplateResult(list = list, createdItemCount = 0)
        }
        val categoryId = params.categoryId
            ?: categoryRepository.getAllCategoriesSync().firstOrNull()?.id
            ?: return CreateSharedListFromTemplateResult(list = list, createdItemCount = 0)
        val today = LocalDate.now()
        var created = 0
        titles.forEach { title ->
            addTask(
                AddTaskParams(
                    title = title,
                    description = "",
                    date = today,
                    isRepeating = false,
                    repeatInterval = 0,
                    repeatType = com.example.lifeos.domain.model.RepeatType.NONE,
                    notificationTime = LocalTime.of(9, 0),
                    hasNotification = false,
                    remindBeforeOffsets = listOf(0),
                    categoryId = categoryId,
                    kind = LifeItemKind.TASK,
                    sharedListId = list.id,
                    gtdStatus = GtdStatus.NEXT,
                ),
            )
            created += 1
        }
        return CreateSharedListFromTemplateResult(list = list, createdItemCount = created)
    }
}
