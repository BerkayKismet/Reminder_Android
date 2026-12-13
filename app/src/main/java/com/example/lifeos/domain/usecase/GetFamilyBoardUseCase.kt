package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.SharedListActivityComposer
import com.example.lifeos.domain.model.FamilyBoard
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Aktif paylaşılan listelerdeki açık işler + son tamamlananlar + liste özeti.
 * Sosyal feed / push değildir; sync sonrası yerel truth.
 */
class GetFamilyBoardUseCase @Inject constructor(
    private val sharedListRepository: SharedListRepository,
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(): FamilyBoard {
        val lists = sharedListRepository.getAllSharedLists().filter { !it.isArchived }
        if (lists.isEmpty()) return FamilyBoard()
        val tasksByListId = lists.associateBy({ it.id }) {
            taskRepository.getTasksBySharedListId(it.id)
        }
        return SharedListActivityComposer.compose(
            lists = lists,
            tasksByListId = tasksByListId,
        )
    }
}
