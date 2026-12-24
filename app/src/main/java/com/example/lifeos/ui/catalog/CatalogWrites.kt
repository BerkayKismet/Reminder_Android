package com.example.lifeos.ui.catalog

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedListTemplate
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.usecase.ArchiveAssetUseCase
import com.example.lifeos.domain.usecase.ArchiveGoalUseCase
import com.example.lifeos.domain.usecase.ArchivePersonUseCase
import com.example.lifeos.domain.usecase.ArchiveProjectUseCase
import com.example.lifeos.domain.usecase.ArchiveSharedListUseCase
import com.example.lifeos.domain.usecase.ContactsMergeCandidate
import com.example.lifeos.domain.usecase.CreateBillReminderUseCase
import com.example.lifeos.domain.usecase.CreateCareTasksUseCase
import com.example.lifeos.domain.usecase.SetSharedCompletionMemberUseCase
import com.example.lifeos.domain.usecase.CreateMaintenanceReminderUseCase
import com.example.lifeos.domain.usecase.MaintenanceChange
import com.example.lifeos.domain.usecase.UpdateAssetMaintenanceUseCase
import com.example.lifeos.domain.usecase.CreatePersonCommitmentUseCase
import com.example.lifeos.domain.usecase.SetAssetDateUseCase
import com.example.lifeos.domain.usecase.CreateSharedListFromTemplateParams
import com.example.lifeos.domain.usecase.CreateSharedListFromTemplateUseCase
import com.example.lifeos.domain.usecase.ImportContactsUseCase
import com.example.lifeos.domain.usecase.JoinSharedListByInviteCodeUseCase
import com.example.lifeos.domain.usecase.MarkPersonContactedUseCase
import com.example.lifeos.domain.usecase.MergePeopleUseCase
import com.example.lifeos.domain.usecase.RenewSharedListInviteUseCase
import com.example.lifeos.domain.usecase.UndoContactsImportUseCase
import com.example.lifeos.domain.usecase.UpsertGoalParams
import com.example.lifeos.domain.usecase.UpsertGoalUseCase
import com.example.lifeos.domain.usecase.UpsertPlaceParams
import com.example.lifeos.domain.usecase.UpsertPlaceUseCase
import com.example.lifeos.domain.usecase.UpsertProjectParams
import com.example.lifeos.domain.usecase.UpsertProjectUseCase
import com.example.lifeos.notification.TaskNotificationCoordinator
import com.example.lifeos.ui.SessionRefresh
import com.example.lifeos.ui.SessionRefreshKind
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.TaskScheduleCommands
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import com.example.lifeos.ui.location.PlaceCoordinateSaver
import javax.inject.Inject

/**
 * Katalog yazma sonucu. ViewModel bunu UI state'e uygular; bu sınıf state tutmaz.
 */
data class CatalogWriteOutcome(
    val message: TaskUserMessage? = null,
    val contactsEffect: CatalogContactsEffect? = null,
)

sealed interface CatalogContactsEffect {
    data class ReplaceImport(
        val batchId: String?,
        val mergeCandidates: List<ContactsMergeCandidate>,
    ) : CatalogContactsEffect

    data class ClearImportIfBatch(val batchId: String) : CatalogContactsEffect

    data class RemoveMergeIds(val personIds: Set<Long>) : CatalogContactsEffect

    data object ClearMergeCandidates : CatalogContactsEffect
}

/**
 * Kategori, kişi, varlık, liste, proje, hedef ve yer yazmaları.
 */
class CatalogWrites @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val personRepository: PersonRepository,
    private val assetRepository: AssetRepository,
    private val placeRepository: PlaceRepository,
    private val archivePersonUseCase: ArchivePersonUseCase,
    private val archiveAssetUseCase: ArchiveAssetUseCase,
    private val archiveSharedListUseCase: ArchiveSharedListUseCase,
    private val upsertProjectUseCase: UpsertProjectUseCase,
    private val archiveProjectUseCase: ArchiveProjectUseCase,
    private val upsertGoalUseCase: UpsertGoalUseCase,
    private val archiveGoalUseCase: ArchiveGoalUseCase,
    private val upsertPlaceUseCase: UpsertPlaceUseCase,
    private val createSharedListFromTemplateUseCase: CreateSharedListFromTemplateUseCase,
    private val joinSharedListByInviteCodeUseCase: JoinSharedListByInviteCodeUseCase,
    private val renewSharedListInviteUseCase: RenewSharedListInviteUseCase,
    private val markPersonContactedUseCase: MarkPersonContactedUseCase,
    private val importContactsUseCase: ImportContactsUseCase,
    private val undoContactsImportUseCase: UndoContactsImportUseCase,
    private val mergePeopleUseCase: MergePeopleUseCase,
    private val createMaintenanceReminderUseCase: CreateMaintenanceReminderUseCase,
    private val createBillReminderUseCase: CreateBillReminderUseCase,
    private val notifications: TaskNotificationCoordinator,
    private val placeCoordinateSaver: PlaceCoordinateSaver,
    private val sessionRefresh: SessionRefresh,
    private val createPersonCommitmentUseCase: CreatePersonCommitmentUseCase,
    private val setAssetDateUseCase: SetAssetDateUseCase,
    private val taskSchedule: TaskScheduleCommands,
    private val updateAssetMaintenanceUseCase: UpdateAssetMaintenanceUseCase,
    private val createCareTasksUseCase: CreateCareTasksUseCase,
    private val setSharedCompletionMemberUseCase: SetSharedCompletionMemberUseCase,
) {

    suspend fun addCategory(name: String): CatalogWriteOutcome {
        categoryRepository.insertCategory(Category(name = name, color = 0L))
        return CatalogWriteOutcome()
    }

    suspend fun updateCategory(category: Category): CatalogWriteOutcome {
        categoryRepository.updateCategory(category)
        return CatalogWriteOutcome()
    }

    suspend fun deleteCategory(category: Category): CatalogWriteOutcome {
        categoryRepository.deleteCategory(category)
        return CatalogWriteOutcome()
    }

    suspend fun upsertPerson(person: Person): CatalogWriteOutcome {
        if (person.id == 0L) {
            personRepository.insertPerson(person)
        } else {
            personRepository.withPersonTransaction {
                val current = personRepository.getPersonById(person.id) ?: return@withPersonTransaction
                personRepository.updatePerson(
                    person.copy(
                        lastContactAt = current.lastContactAt,
                        contactHistory = current.contactHistory,
                        isArchived = current.isArchived,
                    ),
                )
            }
        }
        return CatalogWriteOutcome()
    }

    suspend fun archivePerson(personId: Long): CatalogWriteOutcome {
        archivePersonUseCase(personId)
        return CatalogWriteOutcome()
    }

    suspend fun markPersonContacted(
        personId: Long,
        date: LocalDate = LocalDate.now(),
        note: String = "",
    ): CatalogWriteOutcome = writeContact { markPersonContactedUseCase(personId, date, note) }

    suspend fun undoPersonContact(personId: Long, contactId: String): CatalogWriteOutcome =
        writeContact { markPersonContactedUseCase.undo(personId, contactId) }

    private suspend fun writeContact(operation: suspend () -> Person?): CatalogWriteOutcome = try {
        val saved = operation()
        CatalogWriteOutcome(message = TaskUserMessage.TaskUpdateFailed.takeIf { saved == null || saved.isArchived })
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        CatalogWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)
    }

    suspend fun createPersonCommitment(action: CatalogUserAction.CreatePersonCommitment): CatalogWriteOutcome {
        val task = try {
            createPersonCommitmentUseCase(action.personId, action.kind, action.title, action.date)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } ?: return CatalogWriteOutcome(message = TaskUserMessage.TaskAddFailed)

        sessionRefresh.request(SessionRefreshKind.TASKS)
        val message = try {
            taskSchedule.messageFor(taskSchedule.scheduleAll(listOf(task)), TaskUserMessage.TaskAdded)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            TaskUserMessage.TaskUpdatedAlarmSyncFailed
        }
        return CatalogWriteOutcome(message = message)
    }

    suspend fun importContacts(): CatalogWriteOutcome {
        return runCatching {
            importContactsUseCase()
        }.fold(
            onSuccess = { result ->
                if (result == null) {
                    return CatalogWriteOutcome(message = TaskUserMessage.ContactsPermissionNeeded)
                }
                val batchId = result.batchId.takeIf { it.isNotBlank() }
                CatalogWriteOutcome(
                    message = TaskUserMessage.ContactsImportSuccess(
                        imported = result.importedCount,
                        merges = result.mergeCandidates.size,
                    ),
                    contactsEffect = CatalogContactsEffect.ReplaceImport(
                        batchId = batchId,
                        mergeCandidates = result.mergeCandidates,
                    ),
                )
            },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.ContactsImportFailed)
        }
    }

    suspend fun undoContactsImport(batchId: String): CatalogWriteOutcome {
        return runCatching {
            undoContactsImportUseCase(batchId)
        }.fold(
            onSuccess = { removed ->
                CatalogWriteOutcome(
                    message = TaskUserMessage.ContactsImportUndoSuccess(removed),
                    contactsEffect = CatalogContactsEffect.ClearImportIfBatch(batchId),
                )
            },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.ContactsImportFailed)
        }
    }

    suspend fun mergePeople(keepId: Long, discardId: Long): CatalogWriteOutcome {
        return runCatching {
            mergePeopleUseCase(keepId = keepId, discardId = discardId)
        }.fold(
            onSuccess = { merged ->
                CatalogWriteOutcomes.mergePeople(
                    merged = merged,
                    keepId = keepId,
                    discardId = discardId,
                )
            },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.ContactsImportFailed)
        }
    }

    fun dismissContactsMergeCandidates(): CatalogWriteOutcome =
        CatalogWriteOutcome(contactsEffect = CatalogContactsEffect.ClearMergeCandidates)

    suspend fun upsertAsset(asset: Asset): CatalogWriteOutcome {
        if (asset.id == 0L) {
            assetRepository.insertAsset(asset)
            return CatalogWriteOutcome()
        }
        val stored = assetRepository.getAssetById(asset.id)
        if (stored?.maintenance?.isActive == true) {
            return updateMaintenance(asset.id, MaintenanceChange.EditAsset(asset))
        }
        assetRepository.updateAsset(stored?.let { asset.copy(maintenance = it.maintenance) } ?: asset)
        return CatalogWriteOutcome()
    }

    suspend fun updateMaintenance(assetId: Long, change: MaintenanceChange): CatalogWriteOutcome {
        val result = try {
            updateAssetMaintenanceUseCase(assetId, change)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } ?: return CatalogWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)

        sessionRefresh.request(SessionRefreshKind.TASKS)
        val message = try {
            taskSchedule.cancelAll(result.cancelledIds)
            val task = result.scheduled
            if (task == null) {
                TaskUserMessage.TaskUpdated
            } else {
                taskSchedule.messageFor(taskSchedule.scheduleAll(listOf(task)), TaskUserMessage.TaskUpdated)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            TaskUserMessage.TaskUpdatedAlarmSyncFailed
        }
        return CatalogWriteOutcome(message = message)
    }

    suspend fun archiveAsset(assetId: Long): CatalogWriteOutcome {
        val removed = archiveAssetUseCase(assetId).orEmpty()
        if (removed.isNotEmpty()) {
            taskSchedule.cancelAll(removed)
            sessionRefresh.request(SessionRefreshKind.TASKS)
        }
        return CatalogWriteOutcome()
    }

    suspend fun setAssetDate(action: CatalogUserAction.SetAssetDate): CatalogWriteOutcome {
        val result = try {
            setAssetDateUseCase(action.assetId, action.kind, action.date, action.daysBefore)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } ?: return CatalogWriteOutcome(message = TaskUserMessage.TaskUpdateFailed)

        sessionRefresh.request(SessionRefreshKind.TASKS)
        val message = try {
            taskSchedule.cancelAll(result.removedIds)
            val task = result.task
            if (task == null) {
                TaskUserMessage.TaskUpdated
            } else {
                // Eski tarihin alarmı ve ertelemesi yenisi kurulmadan önce kapatılır.
                taskSchedule.cancel(task.id)
                taskSchedule.messageFor(taskSchedule.scheduleAll(listOf(task)), TaskUserMessage.TaskUpdated)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            TaskUserMessage.TaskUpdatedAlarmSyncFailed
        }
        return CatalogWriteOutcome(message = message)
    }

    suspend fun createSharedList(
        displayName: String,
        template: SharedListTemplate,
    ): CatalogWriteOutcome {
        return runCatching {
            createSharedListFromTemplateUseCase(
                CreateSharedListFromTemplateParams(
                    displayName = displayName,
                    template = template,
                ),
            )
        }.fold(
            onSuccess = { result ->
                CatalogWriteOutcome(
                    message = if (result != null) {
                        TaskUserMessage.SharedListCreated
                    } else {
                        TaskUserMessage.SharedListCreateFailed
                    },
                )
            },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.SharedListCreateFailed)
        }
    }

    suspend fun joinSharedList(inviteCode: String): CatalogWriteOutcome {
        return runCatching {
            joinSharedListByInviteCodeUseCase(inviteCode)
        }.fold(
            onSuccess = CatalogWriteOutcomes::joinSharedList,
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.SharedListJoinFailed)
        }
    }

    suspend fun archiveSharedList(sharedListId: Long): CatalogWriteOutcome {
        archiveSharedListUseCase(sharedListId)
        return CatalogWriteOutcome()
    }

    suspend fun renewSharedListInvite(sharedListId: Long): CatalogWriteOutcome {
        return runCatching {
            renewSharedListInviteUseCase(sharedListId)
        }.fold(
            onSuccess = { renewed ->
                CatalogWriteOutcome(
                    message = if (renewed != null) {
                        TaskUserMessage.SharedListInviteRenewed
                    } else {
                        TaskUserMessage.SharedListInviteRenewFailed
                    },
                )
            },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.SharedListInviteRenewFailed)
        }
    }

    suspend fun upsertProject(project: Project): CatalogWriteOutcome {
        return runCatching {
            upsertProjectUseCase(
                UpsertProjectParams(
                    existingId = project.id,
                    title = project.title,
                    categoryId = project.categoryId,
                    status = project.status,
                    targetDate = project.targetDate,
                    notes = project.notes,
                    isArchived = project.isArchived,
                    createdAt = project.createdAt,
                ),
            )
        }.fold(
            onSuccess = { CatalogWriteOutcome(message = TaskUserMessage.ProjectSaved) },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.ProjectSaveFailed)
        }
    }

    suspend fun archiveProject(projectId: Long): CatalogWriteOutcome {
        archiveProjectUseCase(projectId)
        return CatalogWriteOutcome()
    }

    suspend fun upsertGoal(goal: Goal, expected: Goal? = null): CatalogWriteOutcome {
        return runCatching {
            upsertGoalUseCase(
                UpsertGoalParams(
                    existingId = goal.id,
                    progressHistory = goal.progressHistory,
                    expected = expected,
                    title = goal.title,
                    categoryId = goal.categoryId,
                    projectId = goal.projectId,
                    linkedHabitId = goal.linkedHabitId,
                    metricTarget = goal.metricTarget,
                    metricUnit = goal.metricUnit,
                    currentValue = goal.currentValue,
                    period = goal.period,
                    startDate = goal.startDate,
                    endDate = goal.endDate,
                    status = goal.status,
                    notes = goal.notes,
                    isArchived = goal.isArchived,
                    createdAt = goal.createdAt,
                ),
            )
        }.fold(
            onSuccess = { CatalogWriteOutcome(message = TaskUserMessage.GoalSaved) },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.GoalSaveFailed)
        }
    }

    suspend fun archiveGoal(goalId: Long): CatalogWriteOutcome {
        archiveGoalUseCase(goalId)
        return CatalogWriteOutcome()
    }

    suspend fun upsertPlace(place: Place): CatalogWriteOutcome {
        return runCatching {
            upsertPlaceUseCase(
                UpsertPlaceParams(
                    existingId = place.id,
                    key = place.key,
                    label = place.label,
                    kind = place.kind,
                    latitude = place.latitude,
                    longitude = place.longitude,
                    radiusMeters = place.radiusMeters,
                    isArchived = place.isArchived,
                    createdAt = place.createdAt,
                ),
            )
        }.fold(
            onSuccess = { CatalogWriteOutcome(message = TaskUserMessage.PlaceSaved) },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.PlaceSaveFailed)
        }
    }

    suspend fun archivePlace(id: Long): CatalogWriteOutcome {
        placeRepository.archivePlace(id, archived = true)
        return CatalogWriteOutcome()
    }

    suspend fun savePlaceCoordinates(
        placeKey: String,
        latitude: Double?,
        longitude: Double?,
    ): CatalogWriteOutcome {
        return when (placeCoordinateSaver.save(placeKey, latitude, longitude)) {
            PlaceCoordinateSaver.Outcome.SAVED ->
                CatalogWriteOutcome(message = TaskUserMessage.LocationSaved)
            PlaceCoordinateSaver.Outcome.PERMISSION_NEEDED ->
                CatalogWriteOutcome(message = TaskUserMessage.LocationPermissionNeeded)
        }
    }

    suspend fun createMaintenanceReminder(assetId: Long): CatalogWriteOutcome {
        // Defteri olan varlıkta ikinci bir iş açılmaz.
        if (assetRepository.getAssetById(assetId)?.maintenance?.isActive == true) {
            return updateMaintenance(assetId, MaintenanceChange.OpenNow)
        }
        return runCatching {
            val result = createMaintenanceReminderUseCase(assetId) ?: return@runCatching null
            if (result.task.hasNotification) {
                notifications.scheduleAll(listOf(result.task))
            }
            sessionRefresh.request(SessionRefreshKind.TASKS)
            result
        }.fold(
            onSuccess = { result ->
                CatalogWriteOutcome(
                    message = if (result != null) {
                        TaskUserMessage.MaintenanceReminderCreated
                    } else {
                        TaskUserMessage.MaintenanceReminderFailed
                    },
                )
            },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.MaintenanceReminderFailed)
        }
    }

    suspend fun createCareTasks(action: CatalogUserAction.CreateCareTasks): CatalogWriteOutcome {
        val tasks = try {
            createCareTasksUseCase(action.assetId, action.templates, action.sharedListId, action.newListName)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } ?: return CatalogWriteOutcome(message = TaskUserMessage.TaskAddFailed)

        sessionRefresh.request(SessionRefreshKind.TASKS)
        val message = try {
            taskSchedule.messageFor(taskSchedule.scheduleAll(tasks), TaskUserMessage.TaskAdded)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            TaskUserMessage.TaskUpdatedAlarmSyncFailed
        }
        return CatalogWriteOutcome(message = message)
    }

    suspend fun setSharedCompletionMember(taskId: Long, member: String): CatalogWriteOutcome {
        val saved = try {
            setSharedCompletionMemberUseCase(taskId, member)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
        return CatalogWriteOutcome(message = TaskUserMessage.TaskUpdateFailed.takeUnless { saved })
    }

    suspend fun createBillReminder(title: String, assetId: Long?): CatalogWriteOutcome {
        return runCatching {
            val task = createBillReminderUseCase(title = title, assetId = assetId)
                ?: return@runCatching null
            if (task.hasNotification) {
                notifications.scheduleAll(listOf(task))
            }
            sessionRefresh.request(SessionRefreshKind.TASKS)
            task
        }.fold(
            onSuccess = { task ->
                CatalogWriteOutcome(
                    message = if (task != null) {
                        TaskUserMessage.BillReminderCreated
                    } else {
                        TaskUserMessage.BillReminderFailed
                    },
                )
            },
        ) {
            CatalogWriteOutcome(message = TaskUserMessage.BillReminderFailed)
        }
    }
}
