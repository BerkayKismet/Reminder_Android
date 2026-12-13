package com.example.lifeos.ui.catalog

import com.example.lifeos.domain.CommandPaletteItem
import com.example.lifeos.domain.GlobalSearchHitType
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CatalogUiStateTest {

    @Test
    fun birthdayDates_mapsPeopleBirthdaysOntoRequestedYear() {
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
            state.birthdayDates(2026),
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
}
