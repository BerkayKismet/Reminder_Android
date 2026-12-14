package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SavedViewRulesTest {

    @Test
    fun capture_requiresNameAndAtLeastOneCriterion() {
        assertNull(
            SavedViewRules.capture(
                name = "  ",
                openOnly = true,
            ),
        )
        assertNull(
            SavedViewRules.capture(name = "Boş"),
        )
        val view = SavedViewRules.capture(
            name = "  Evde kısa  ",
            placeKey = SavedPlaceKeys.HOME,
            maxEstimatedMinutes = 15,
            openOnly = true,
        )
        assertNotNull(view)
        assertEquals("Evde kısa", view!!.name)
        assertEquals(SavedPlaceKeys.HOME, view.placeKey)
        assertEquals(15, view.maxEstimatedMinutes)
        assertTrue(view.openOnly)
    }

    @Test
    fun matches_homeUnder15Open_filtersLiveCriteria() {
        val view = SavedViewRules.capture(
            name = "Evde, 15 dk, açık",
            placeKey = "HOME",
            maxEstimatedMinutes = 15,
            openOnly = true,
        )!!

        val matching = task(
            id = 1,
            placeKey = SavedPlaceKeys.HOME,
            estimatedMinutes = 10,
            isCompleted = false,
        )
        val tooLong = matching.copy(id = 2, estimatedMinutes = 20)
        val wrongPlace = matching.copy(id = 3, placeKey = SavedPlaceKeys.WORK)
        val done = matching.copy(id = 4, isCompleted = true)
        val noEstimate = matching.copy(id = 5, estimatedMinutes = null)
        val laterMatch = matching.copy(id = 6, title = "Yeni eşleşen")

        assertTrue(SavedViewRules.matches(matching, view))
        assertFalse(SavedViewRules.matches(tooLong, view))
        assertFalse(SavedViewRules.matches(wrongPlace, view))
        assertFalse(SavedViewRules.matches(done, view))
        assertFalse(SavedViewRules.matches(noEstimate, view))
        assertTrue(SavedViewRules.matches(laterMatch, view))
    }

    @Test
    fun matches_combinesTagsAndCategoriesWithAndSemantics() {
        val view = SavedViewRules.capture(
            name = "Okul telefon",
            categoryIds = setOf(2L),
            tags = listOf("telefon", "okul"),
        )!!

        assertTrue(
            SavedViewRules.matches(
                task(id = 1, categoryId = 2, tags = listOf("Okul", "telefon", "ekstra")),
                view,
            ),
        )
        assertFalse(
            SavedViewRules.matches(
                task(id = 2, categoryId = 2, tags = listOf("telefon")),
                view,
            ),
        )
        assertFalse(
            SavedViewRules.matches(
                task(id = 3, categoryId = 1, tags = listOf("telefon", "okul")),
                view,
            ),
        )
    }

    @Test
    fun upsert_updatesSameIdAndCapsAtMax() {
        val first = SavedViewRules.capture(name = "A", openOnly = true, id = "a")!!
        val updated = first.copy(name = "A2")
        val withUpdate = SavedViewRules.upsert(listOf(first), updated)
        assertEquals(1, withUpdate.size)
        assertEquals("A2", withUpdate.single().name)

        val many = (1..SavedViewRules.MAX_VIEWS).map { index ->
            SavedViewRules.capture(
                name = "V$index",
                openOnly = true,
                id = "id$index",
            )!!
        }
        val overflow = SavedViewRules.capture(
            name = "Yeni",
            showStarredOnly = true,
            id = "overflow",
        )!!
        val capped = SavedViewRules.upsert(many, overflow)
        assertEquals(SavedViewRules.MAX_VIEWS, capped.size)
        assertEquals("overflow", capped.last().id)
        assertFalse(capped.any { it.id == "id1" })
    }

    @Test
    fun sameCriteria_ignoresNameAndId() {
        val a = SavedViewRules.capture(
            name = "Bir",
            gtdStatus = GtdStatus.NEXT,
            itemKind = LifeItemKind.TASK,
            id = "1",
        )!!
        val b = a.copy(id = "2", name = "İki")
        assertTrue(SavedViewRules.sameCriteria(a, b))
        assertFalse(SavedViewRules.sameCriteria(a, a.copy(openOnly = true)))
    }

    private fun task(
        id: Long,
        title: String = "Görev",
        categoryId: Long = 1L,
        tags: List<String> = emptyList(),
        placeKey: String? = null,
        estimatedMinutes: Int? = null,
        isCompleted: Boolean = false,
        isArchived: Boolean = false,
    ): Task = Task(
        id = id,
        title = title,
        date = LocalDate.of(2026, 3, 14),
        categoryId = categoryId,
        tags = tags,
        placeKey = placeKey,
        estimatedMinutes = estimatedMinutes,
        isCompleted = isCompleted,
        isArchived = isArchived,
    )
}
