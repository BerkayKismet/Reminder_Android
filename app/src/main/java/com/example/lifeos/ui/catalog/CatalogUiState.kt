package com.example.lifeos.ui.catalog

import com.example.lifeos.domain.CommandPaletteItem
import com.example.lifeos.domain.GlobalSearchHit
import com.example.lifeos.domain.GlobalSearchMatcher
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.FamilyBoard
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonSpecialDay
import com.example.lifeos.domain.model.annualSpecialDays
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.ContactsMergeCandidate
import java.time.LocalDate

/**
 * Kişi, varlık, proje ve diğer katalog listeleri.
 * Görev listesi state'inden ayrı tutulur; yalnızca ilgili ekran okur.
 */
data class CatalogUiState(
    val categories: List<Category> = emptyList(),
    val people: List<Person> = emptyList(),
    val assets: List<Asset> = emptyList(),
    val sharedLists: List<SharedList> = emptyList(),
    val projects: List<Project> = emptyList(),
    val places: List<Place> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val habitCompletions: List<HabitCompletion> = emptyList(),
    /** T8: ek adlarıyla global arama. */
    val attachments: List<Attachment> = emptyList(),
    val familyBoard: FamilyBoard = FamilyBoard(),
    val lastImportBatchId: String? = null,
    val mergeCandidates: List<ContactsMergeCandidate> = emptyList(),
) {
    fun searchHits(
        query: String,
        activeTasks: List<Task>,
        commands: List<CommandPaletteItem> = emptyList(),
    ): List<GlobalSearchHit> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return GlobalSearchMatcher.searchAll(
            query = trimmed,
            tasks = activeTasks,
            people = people,
            assets = assets,
            projects = projects,
            goals = goals,
            places = places,
            sharedLists = sharedLists,
            attachments = attachments,
            categories = categories,
            commands = commands,
        )
    }

    fun specialDaysIn(year: Int): Map<LocalDate, List<Pair<Person, PersonSpecialDay>>> =
        people.asSequence()
            .filterNot(Person::isArchived)
            .flatMap { person ->
                person.annualSpecialDays().asSequence().mapNotNull { day ->
                    day.dateIn(year)?.let { date -> date to (person to day) }
                }
            }
            .groupBy({ it.first }, { it.second })

    fun taskLinks(activeTasks: List<Task>): CatalogTaskLinks {
        return CatalogTaskLinks(
            byPersonId = activeTasks.groupedBy { it.personId },
            byAssetId = activeTasks.groupedBy { it.assetId },
            bySharedListId = activeTasks.groupedBy { it.sharedListId },
            byProjectId = activeTasks.groupedBy { it.projectId },
        )
    }
}

data class CatalogTaskLinks(
    val byPersonId: Map<Long, List<Task>> = emptyMap(),
    val byAssetId: Map<Long, List<Task>> = emptyMap(),
    val bySharedListId: Map<Long, List<Task>> = emptyMap(),
    val byProjectId: Map<Long, List<Task>> = emptyMap(),
)

private fun List<Task>.groupedBy(idOf: (Task) -> Long?): Map<Long, List<Task>> {
    return mapNotNull { task -> idOf(task)?.let { id -> id to task } }
        .groupBy(keySelector = { it.first }, valueTransform = { it.second })
}
