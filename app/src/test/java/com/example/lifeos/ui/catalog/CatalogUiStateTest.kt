package com.example.lifeos.ui.catalog

import com.example.lifeos.domain.CommandPaletteItem
import com.example.lifeos.domain.GlobalSearchHitType
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonSpecialDay
import com.example.lifeos.domain.model.PersonSpecialDayKind
import java.time.MonthDay
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CatalogUiStateTest {
    @Test
    fun specialDaysInDeduplicatesLegacyEntryAndExcludesArchivedPeople() {
        val day = PersonSpecialDay(PersonSpecialDayKind.BIRTHDAY, MonthDay.of(1, 2))
        val person = Person(
            id = 1,
            displayName = "Ada",
            birthday = LocalDate.of(1990, 1, 2),
            specialDays = listOf(day),
        )
        val state = CatalogUiState(people = listOf(person, person.copy(id = 2, isArchived = true)))
        assertEquals(mapOf(LocalDate.of(2027, 1, 2) to listOf(person to day)), state.specialDaysIn(2027))
    }


    @Test
    fun specialDaysIn_mapsLegacyBirthdaysOntoRequestedYear() {
        val state = CatalogUiState(
            people = listOf(
                Person(id = 1, displayName = "A", birthday = LocalDate.of(1990, 5, 12)),
                Person(id = 2, displayName = "B", birthday = LocalDate.of(2001, 12, 31)),
                Person(id = 3, displayName = "C"),
            ),
        )

        assertEquals(
            setOf(
                LocalDate.of(2026, 5, 12),
                LocalDate.of(2026, 12, 31),
            ),
            state.specialDaysIn(2026).keys,
        )
    }

    @Test
    fun taskLinks_groupsActiveTasksByCatalogIds() {
        val tasks = listOf(
            Task(id = 1, title = "P", date = LocalDate.of(2026, 3, 10), categoryId = 1, personId = 7),
            Task(id = 2, title = "A", date = LocalDate.of(2026, 3, 10), categoryId = 1, assetId = 3),
            Task(id = 3, title = "S", date = LocalDate.of(2026, 3, 10), categoryId = 1, sharedListId = 9),
            Task(id = 4, title = "J", date = LocalDate.of(2026, 3, 10), categoryId = 1, projectId = 4),
            Task(id = 5, title = "X", date = LocalDate.of(2026, 3, 10), categoryId = 1),
        )

        val (byPersonId, byAssetId, bySharedListId, byProjectId) = CatalogUiState().taskLinks(tasks)

        assertEquals(listOf(1L), byPersonId[7L]?.map { (id) -> id })
        assertEquals(listOf(2L), byAssetId[3L]?.map { (id) -> id })
        assertEquals(listOf(3L), bySharedListId[9L]?.map { (id) -> id })
        assertEquals(listOf(4L), byProjectId[4L]?.map { (id) -> id })
        assertTrue(byPersonId[99L].isNullOrEmpty())
    }

    @Test
    fun searchHits_preservesRecordIdentityAndOrderAlongsideCommands() {
        val state = CatalogUiState(
            people = listOf(
                Person(id = 12, displayName = "Ada", relationLabel = "Okul"),
                Person(id = 5, displayName = "Ada", relationLabel = "Aile"),
            ),
        )
        val commands = listOf(CommandPaletteItem("settings", "Ayarlar", listOf("Ada")))

        val results = state.searchHits("Ada", activeTasks = emptyList(), commands = commands)

        assertEquals(GlobalSearchHitType.COMMAND, results.first().type)
        assertEquals("settings", results.first().subtitle)
        assertEquals(listOf(12L, 5L), results.drop(1).map { it.id })
        assertEquals(listOf("Okul", "Aile"), results.drop(1).map { it.subtitle })
    }

    @Test
    fun searchHits_returnsEmptyForBlankQuery() {
        val state = CatalogUiState(
            people = listOf(Person(id = 1, displayName = "Ali")),
        )

        assertTrue(state.searchHits("   ", activeTasks = emptyList()).isEmpty())
    }

    @Test
    fun searchHits_includesPlaceListSubtaskAndAttachment() {
        val state = CatalogUiState(
            places = listOf(Place(id = 2, key = "work", label = "Ofis", kind = PlaceKind.WORK)),
            sharedLists = listOf(
                SharedList(id = 3, displayName = "Okul çantası", inviteCode = "XYZ999"),
            ),
            attachments = listOf(
                Attachment(
                    id = 8,
                    displayName = "okul-form.pdf",
                    relativePath = "attachments/a.pdf",
                    mimeType = "application/pdf",
                    personId = 1,
                ),
            ),
        )
        val tasks = listOf(
            Task(
                id = 11,
                title = "Hazırlık",
                date = LocalDate.of(2026, 5, 1),
                categoryId = 1,
                subtasks = listOf(SubTask(title = "Form imzala")),
            ),
        )

        val byPlace = state.searchHits("Ofis", activeTasks = tasks)
        assertTrue(byPlace.any { it.type == GlobalSearchHitType.PLACE && it.id == 2L })

        val byList = state.searchHits("çantası", activeTasks = tasks)
        assertTrue(byList.any { it.type == GlobalSearchHitType.SHARED_LIST && it.id == 3L })

        val bySubtask = state.searchHits("imzala", activeTasks = tasks)
        assertTrue(bySubtask.any { it.type == GlobalSearchHitType.SUBTASK && it.id == 11L })

        val byAttachment = state.searchHits("okul-form", activeTasks = tasks)
        assertTrue(byAttachment.any { it.type == GlobalSearchHitType.ATTACHMENT && it.id == 8L })
    }
}
