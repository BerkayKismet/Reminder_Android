package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.sync.SyncConflictPreview
import com.example.lifeos.domain.sync.SyncConflictResolver
import com.example.lifeos.domain.sync.SyncDiffKind
import com.example.lifeos.domain.sync.SyncDiffRules
import com.example.lifeos.domain.sync.SyncRecordRef
import com.example.lifeos.domain.sync.SyncRemoteJsonCounts
import com.example.lifeos.domain.sync.SyncRemoteJsonRecords
import com.example.lifeos.domain.sync.SyncSnapshot
import javax.inject.Inject

/**
 * Uzak sync anlık görüntüsü ile yerel sayıları ve kayıt farklarını karşılaştırır (S7).
 * Restore yapmaz.
 */
class BuildSyncConflictPreviewUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val personRepository: PersonRepository,
    private val sharedListRepository: SharedListRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(remote: SyncSnapshot, plainJson: String): SyncConflictPreview {
        val localTasks = taskRepository.getAllTasks()
        val localPeople = personRepository.getAllPeople()
        val localLists = sharedListRepository.getAllSharedLists()
        val localCategories = categoryRepository.getAllCategoriesSync()

        val remoteTasks = SyncRemoteJsonRecords.records(
            plainJson = plainJson,
            arrayKey = "tasks",
            titleKeys = listOf("title", "taskItem"),
        )
        val remotePeople = SyncRemoteJsonRecords.records(
            plainJson = plainJson,
            arrayKey = "people",
            titleKeys = listOf("displayName"),
        )
        val remoteLists = SyncRemoteJsonRecords.records(
            plainJson = plainJson,
            arrayKey = "sharedLists",
            titleKeys = listOf("displayName"),
        )
        val remoteCategories = SyncRemoteJsonRecords.records(
            plainJson = plainJson,
            arrayKey = "categories",
            titleKeys = listOf("name"),
        )

        val recordDiffs = SyncDiffRules.combine(
            SyncDiffRules.diff(
                kind = SyncDiffKind.TASK,
                local = localTasks.map { SyncRecordRef(it.id, it.title) },
                remote = remoteTasks,
            ),
            SyncDiffRules.diff(
                kind = SyncDiffKind.PERSON,
                local = localPeople.map { SyncRecordRef(it.id, it.displayName) },
                remote = remotePeople,
            ),
            SyncDiffRules.diff(
                kind = SyncDiffKind.SHARED_LIST,
                local = localLists.map { SyncRecordRef(it.id, it.displayName) },
                remote = remoteLists,
            ),
            SyncDiffRules.diff(
                kind = SyncDiffKind.CATEGORY,
                local = localCategories.map { SyncRecordRef(it.id, it.name) },
                remote = remoteCategories,
            ),
        )

        return SyncConflictPreview(
            remoteCreatedAtEpochMs = remote.createdAtEpochMs,
            remoteContentVersion = remote.contentVersion,
            localTaskCount = localTasks.size,
            remoteTaskCount = SyncRemoteJsonCounts.arrayLength(plainJson, "tasks"),
            localPeopleCount = localPeople.size,
            remotePeopleCount = SyncRemoteJsonCounts.arrayLength(plainJson, "people"),
            localSharedListCount = localLists.size,
            remoteSharedListCount = SyncRemoteJsonCounts.arrayLength(plainJson, "sharedLists"),
            localCategoryCount = localCategories.size,
            remoteCategoryCount = SyncRemoteJsonCounts.arrayLength(plainJson, "categories"),
            policy = SyncConflictResolver.DefaultPolicy,
            recordDiffs = recordDiffs,
        )
    }
}
