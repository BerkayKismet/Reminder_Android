package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Paylaşılan listeyi soft arşivler ve bağlı görevlerde [sharedListId] bağını koparır.
 */
class ArchiveSharedListUseCase @Inject constructor(
    private val sharedListRepository: SharedListRepository,
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(sharedListId: Long): Boolean {
        val list = sharedListRepository.getSharedListById(sharedListId) ?: return false
        if (list.isArchived) return true
        taskRepository.clearSharedListLinks(sharedListId)
        sharedListRepository.archiveSharedList(sharedListId, archived = true)
        return true
    }
}
