package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskFiltersTest {

    @Test
    fun activeCount_countsItemKindOnlyFilter() {
        val filters = TaskFilters(itemKind = LifeItemKind.EVENT)

        assertEquals(1, filters.activeCount)
        assertTrue(filters.isActive)
    }

    @Test
    fun activeCount_countsEachCategoryAndTagAndIgnoresInvalidValues() {
        assertEquals(
            4,
            TaskFilters(categoryIds = setOf(1L, 2L), tags = setOf("iş", "ev")).activeCount,
        )
        assertFalse(TaskFilters(placeKey = " ", maxEstimatedMinutes = 0).isActive)
    }

    @Test
    fun savedViewRoundTrip_restoresAllTenFields() {
        val filters = TaskFilters(
            categoryIds = setOf(1L),
            tags = setOf("iş"),
            projectId = 9L,
            gtdStatus = GtdStatus.entries.first(),
            starredOnly = true,
            archivedOnly = true,
            hideCompleted = true,
            placeKey = "home",
            maxEstimatedMinutes = 15,
            itemKind = LifeItemKind.EVENT,
        )

        val view = requireNotNull(filters.toSavedView("Hepsi"))

        assertEquals(filters, TaskFilters.from(view))
        assertEquals(10, TaskFilters.from(view).activeCount)
    }

    @Test
    fun toSavedView_returnsNullWithoutCriteria() {
        assertNull(TaskFilters().toSavedView("Boş"))
    }

    @Test
    fun toggles_selectThenClearSameValue() {
        val selected = TaskFilters()
            .toggleCategory(3L)
            .toggleTag("İş")
            .togglePlaceKey(" Home ")
            .toggleMaxEstimatedMinutes(30)

        assertEquals("home", selected.placeKey)
        assertEquals(30, selected.maxEstimatedMinutes)
        assertEquals(
            TaskFilters(),
            selected
                .toggleCategory(3L)
                .toggleTag("iş")
                .togglePlaceKey("home")
                .toggleMaxEstimatedMinutes(30),
        )
    }

    @Test
    fun renameTag_replacesSelectedTagWithMergedName() {
        val filters = TaskFilters(tags = setOf("eski", "yeni"))

        assertEquals(setOf("yeni"), filters.renameTag(from = "eski", into = "yeni").tags)
    }
}
