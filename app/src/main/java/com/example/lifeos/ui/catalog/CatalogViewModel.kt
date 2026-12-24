package com.example.lifeos.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.usecase.ContactsMergeCandidate
import com.example.lifeos.domain.usecase.EnsureLifeAreasUseCase
import com.example.lifeos.domain.usecase.EnsurePlacesUseCase
import com.example.lifeos.domain.usecase.GetFamilyBoardUseCase
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CatalogViewModel @Inject constructor(
    categoryRepository: CategoryRepository,
    personRepository: PersonRepository,
    assetRepository: AssetRepository,
    sharedListRepository: SharedListRepository,
    projectRepository: ProjectRepository,
    goalRepository: GoalRepository,
    habitRepository: HabitRepository,
    placeRepository: PlaceRepository,
    taskRepository: TaskRepository,
    attachmentRepository: AttachmentRepository,
    private val ensureLifeAreasUseCase: EnsureLifeAreasUseCase,
    private val ensurePlacesUseCase: EnsurePlacesUseCase,
    private val getFamilyBoardUseCase: GetFamilyBoardUseCase,
    private val catalogWrites: CatalogWrites,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    private data class CatalogDirectory(
        val people: List<Person>,
        val assets: List<Asset>,
        val sharedLists: List<SharedList>,
        val projects: List<Project>,
    )

    private data class ContactsImportUi(
        val lastImportBatchId: String? = null,
        val mergeCandidates: List<ContactsMergeCandidate> = emptyList(),
    )

    private val contactsImportUi = MutableStateFlow(ContactsImportUi())

    private val directory = combine(
        personRepository.observeActivePeople(),
        assetRepository.observeActiveAssets(),
        sharedListRepository.observeActiveSharedLists(),
        projectRepository.observeActiveProjects(),
    ) { people, assets, sharedLists, projects ->
        CatalogDirectory(
            people = people,
            assets = assets,
            sharedLists = sharedLists,
            projects = projects,
        )
    }

    private val familyBoardFlow = combine(
        sharedListRepository.observeActiveSharedLists(),
        taskRepository.observeActiveTasks(),
    ) { _, _ -> }
        .mapLatest { getFamilyBoardUseCase() }

    private val habitAndAttachments = combine(
        habitRepository.observeAllCompletions(),
        attachmentRepository.observeAllAttachments(),
    ) { habitCompletions, attachments -> habitCompletions to attachments }

    private val catalogBase = combine(
        categoryRepository.getAllCategories(),
        directory,
        placeRepository.observeActivePlaces(),
        goalRepository.observeActiveGoals(),
        habitAndAttachments,
    ) { categories, (people, assets, sharedLists, projects), places, goals, habitAndAttachmentsPair ->
        val [habitCompletions, attachments] = habitAndAttachmentsPair
        CatalogUiState(
            categories = categories,
            people = people,
            assets = assets,
            sharedLists = sharedLists,
            projects = projects,
            places = places,
            goals = goals,
            habitCompletions = habitCompletions,
            attachments = attachments,
        )
    }

    val uiState: StateFlow<CatalogUiState> = combine(
        catalogBase,
        contactsImportUi,
        familyBoardFlow,
    ) { base, (lastImportBatchId, mergeCandidates), familyBoard ->
        base.copy(
            familyBoard = familyBoard,
            lastImportBatchId = lastImportBatchId,
            mergeCandidates = mergeCandidates,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CatalogUiState(),
    )

    init {
        viewModelScope.launch {
            ensureLifeAreasUseCase()
            ensurePlacesUseCase()
        }
    }

    fun onAction(action: CatalogUserAction) {
        when (action) {
            is CatalogUserAction.AddCategory -> launchWrite {
                catalogWrites.addCategory(action.name)
            }
            is CatalogUserAction.UpdateCategory -> launchWrite {
                catalogWrites.updateCategory(action.category)
            }
            is CatalogUserAction.DeleteCategory -> launchWrite {
                catalogWrites.deleteCategory(action.category)
            }
            is CatalogUserAction.UpsertPerson -> launchWrite {
                catalogWrites.upsertPerson(action.person)
            }
            is CatalogUserAction.ArchivePerson -> launchWrite {
                catalogWrites.archivePerson(action.personId)
            }
            is CatalogUserAction.MarkPersonContacted -> launchWrite {
                catalogWrites.markPersonContacted(action.personId)
            }
            is CatalogUserAction.RecordPersonContact -> launchWrite {
                val outcome = catalogWrites.markPersonContacted(action.personId, action.date, action.note)
                action.onResult(outcome.message == null)
                outcome
            }
            is CatalogUserAction.UndoPersonContact -> launchWrite {
                catalogWrites.undoPersonContact(action.personId, action.contactId)
            }
            is CatalogUserAction.CreatePersonCommitment -> launchWrite {
                val outcome = catalogWrites.createPersonCommitment(action)
                action.onResult(outcome.message != TaskUserMessage.TaskAddFailed)
                outcome
            }
            CatalogUserAction.ImportContacts -> launchWrite {
                catalogWrites.importContacts()
            }
            is CatalogUserAction.UndoContactsImport -> launchWrite {
                catalogWrites.undoContactsImport(action.batchId)
            }
            is CatalogUserAction.MergePeople -> launchWrite {
                catalogWrites.mergePeople(action.keepId, action.discardId)
            }
            CatalogUserAction.DismissContactsMergeCandidates ->
                applyOutcome(catalogWrites.dismissContactsMergeCandidates())
            is CatalogUserAction.UpsertAsset -> launchWrite {
                catalogWrites.upsertAsset(action.asset)
            }
            is CatalogUserAction.SetAssetDate -> launchWrite {
                val outcome = catalogWrites.setAssetDate(action)
                action.onResult(outcome.message != TaskUserMessage.TaskUpdateFailed)
                outcome
            }
            is CatalogUserAction.UpdateMaintenance -> launchWrite {
                val outcome = catalogWrites.updateMaintenance(action.assetId, action.change)
                action.onResult(outcome.message != TaskUserMessage.TaskUpdateFailed)
                outcome
            }
            is CatalogUserAction.ArchiveAsset -> launchWrite {
                catalogWrites.archiveAsset(action.assetId)
            }
            is CatalogUserAction.CreateMaintenanceReminder -> launchWrite {
                catalogWrites.createMaintenanceReminder(action.assetId)
            }
            is CatalogUserAction.CreateCareTasks -> launchWrite {
                val outcome = catalogWrites.createCareTasks(action)
                action.onResult(outcome.message != TaskUserMessage.TaskAddFailed)
                outcome
            }
            is CatalogUserAction.SetSharedCompletionMember -> launchWrite {
                catalogWrites.setSharedCompletionMember(action.taskId, action.member)
            }
            is CatalogUserAction.CreateBillReminder -> launchWrite {
                catalogWrites.createBillReminder(action.title, action.assetId)
            }
            is CatalogUserAction.CreateSharedList -> launchWrite {
                catalogWrites.createSharedList(action.displayName, action.template)
            }
            is CatalogUserAction.JoinSharedList -> launchWrite {
                catalogWrites.joinSharedList(action.inviteCode)
            }
            is CatalogUserAction.ArchiveSharedList -> launchWrite {
                catalogWrites.archiveSharedList(action.sharedListId)
            }
            is CatalogUserAction.RenewSharedListInvite -> launchWrite {
                catalogWrites.renewSharedListInvite(action.sharedListId)
            }
            is CatalogUserAction.UpsertProject -> launchWrite {
                catalogWrites.upsertProject(action.project)
            }
            is CatalogUserAction.ArchiveProject -> launchWrite {
                catalogWrites.archiveProject(action.projectId)
            }
            is CatalogUserAction.UpsertGoal -> launchWrite {
                val outcome = catalogWrites.upsertGoal(action.goal, action.expected)
                action.onResult(outcome.message == TaskUserMessage.GoalSaved)
                outcome
            }
            is CatalogUserAction.ArchiveGoal -> launchWrite {
                catalogWrites.archiveGoal(action.goalId)
            }
            is CatalogUserAction.UpsertPlace -> launchWrite {
                catalogWrites.upsertPlace(action.place)
            }
            is CatalogUserAction.ArchivePlace -> launchWrite {
                catalogWrites.archivePlace(action.id)
            }
            is CatalogUserAction.SavePlaceCoordinates -> launchWrite {
                catalogWrites.savePlaceCoordinates(
                    placeKey = action.placeKey,
                    latitude = action.latitude,
                    longitude = action.longitude,
                )
            }
        }
    }

    private fun launchWrite(block: suspend () -> CatalogWriteOutcome) {
        viewModelScope.launch { applyOutcome(block()) }
    }

    private fun applyOutcome(outcome: CatalogWriteOutcome) {
        outcome.contactsEffect?.let(::applyContactsEffect)
        outcome.message?.let(userMessageCenter::show)
    }

    private fun applyContactsEffect(effect: CatalogContactsEffect) {
        when (effect) {
            is CatalogContactsEffect.ReplaceImport -> contactsImportUi.value = ContactsImportUi(
                lastImportBatchId = effect.batchId,
                mergeCandidates = effect.mergeCandidates,
            )
            is CatalogContactsEffect.ClearImportIfBatch -> contactsImportUi.update { current ->
                if (current.lastImportBatchId == effect.batchId) {
                    ContactsImportUi()
                } else {
                    current
                }
            }
            is CatalogContactsEffect.RemoveMergeIds -> contactsImportUi.update { current ->
                current.copy(
                    mergeCandidates = current.mergeCandidates.filterNot { [importedPersonId, existingPersonId] ->
                        (importedPersonId in effect.personIds) ||
                            (existingPersonId in effect.personIds)
                    },
                )
            }
            CatalogContactsEffect.ClearMergeCandidates -> contactsImportUi.update {
                it.copy(mergeCandidates = emptyList())
            }
        }
    }
}
