package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.FamilyBoard
import com.example.lifeos.domain.model.FamilyBoardItem
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Aktif paylaşılan listelerdeki tamamlanmamış / arşivlenmemiş açık işler.
 * Sosyal feed değildir.
 */
class GetFamilyBoardUseCase @Inject constructor(
    private val sharedListRepository: SharedListRepository,
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(): FamilyBoard {
        val lists = sharedListRepository.getAllSharedLists().filter { !it.isArchived }
        if (lists.isEmpty()) return FamilyBoard()
        val byId = lists.associateBy { it.id }
        val items = lists.flatMap { list ->
            taskRepository.getTasksBySharedListId(list.id)
                .filter { !it.isCompleted && !it.isArchived }
                .map { task ->
                    FamilyBoardItem(
                        task = task,
                        sharedList = byId.getValue(list.id),
                    )
                }
        }.sortedWith(
            compareBy(
                { it.task.date },
                { it.task.title.lowercase() },
            ),
        )
        return FamilyBoard(openItems = items)
    }
}
