package com.example.lifeos.ui.catalog

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedListTemplate

sealed interface CatalogUserAction {
    data class AddCategory(val name: String) : CatalogUserAction
    data class UpdateCategory(val category: Category) : CatalogUserAction
    data class DeleteCategory(val category: Category) : CatalogUserAction

    data class UpsertPerson(val person: Person) : CatalogUserAction
    data class ArchivePerson(val personId: Long) : CatalogUserAction
    data class MarkPersonContacted(val personId: Long) : CatalogUserAction
    data object ImportContacts : CatalogUserAction
    data class UndoContactsImport(val batchId: String) : CatalogUserAction
    data class MergePeople(val keepId: Long, val discardId: Long) : CatalogUserAction
    data object DismissContactsMergeCandidates : CatalogUserAction

    data class UpsertAsset(val asset: Asset) : CatalogUserAction
    data class ArchiveAsset(val assetId: Long) : CatalogUserAction
    data class CreateMaintenanceReminder(val assetId: Long) : CatalogUserAction
    data class CreateBillReminder(
        val title: String,
        val assetId: Long? = null,
    ) : CatalogUserAction

    data class CreateSharedList(
        val displayName: String,
        val template: SharedListTemplate = SharedListTemplate.NONE,
    ) : CatalogUserAction
    data class JoinSharedList(val inviteCode: String, val displayName: String) : CatalogUserAction
    data class ArchiveSharedList(val sharedListId: Long) : CatalogUserAction
    data class RenewSharedListInvite(val sharedListId: Long) : CatalogUserAction

    data class UpsertProject(val project: Project) : CatalogUserAction
    data class ArchiveProject(val projectId: Long) : CatalogUserAction

    data class UpsertGoal(
        val goal: Goal,
        val expected: Goal? = null,
        val onResult: (Boolean) -> Unit = {},
    ) : CatalogUserAction
    data class ArchiveGoal(val goalId: Long) : CatalogUserAction

    data class UpsertPlace(val place: Place) : CatalogUserAction
    data class ArchivePlace(val id: Long) : CatalogUserAction
    data class SavePlaceCoordinates(
        val placeKey: String,
        val latitude: Double? = null,
        val longitude: Double? = null,
    ) : CatalogUserAction
}
