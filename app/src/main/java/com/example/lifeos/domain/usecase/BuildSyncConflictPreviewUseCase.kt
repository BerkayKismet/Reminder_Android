package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.sync.SyncConflictPreview
import com.example.lifeos.domain.sync.SyncConflictResolver
import com.example.lifeos.domain.sync.SyncRemoteJsonCounts
import com.example.lifeos.domain.sync.SyncSnapshot
import javax.inject.Inject

/**
 * Uzak sync anlık görüntüsü ile yerel sayıları karşılaştırır (önizleme UI).
 * Restore yapmaz.
 */
class BuildSyncConflictPreviewUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val personRepository: PersonRepository,
    private val sharedListRepository: SharedListRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(remote: SyncSnapshot, plainJson: String): SyncConflictPreview {
        return SyncConflictPreview(
            remoteCreatedAtEpochMs = remote.createdAtEpochMs,
            remoteContentVersion = remote.contentVersion,
            localTaskCount = taskRepository.getAllTasks().size,
            remoteTaskCount = SyncRemoteJsonCounts.arrayLength(plainJson, "tasks"),
            localPeopleCount = personRepository.getAllPeople().size,
            remotePeopleCount = SyncRemoteJsonCounts.arrayLength(plainJson, "people"),
            localSharedListCount = sharedListRepository.getAllSharedLists().size,
            remoteSharedListCount = SyncRemoteJsonCounts.arrayLength(plainJson, "sharedLists"),
            localCategoryCount = categoryRepository.getAllCategoriesSync().size,
            remoteCategoryCount = SyncRemoteJsonCounts.arrayLength(plainJson, "categories"),
            policy = SyncConflictResolver.DefaultPolicy,
        )
    }
}
