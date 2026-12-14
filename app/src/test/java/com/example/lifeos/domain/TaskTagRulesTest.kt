package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TaskTagRulesTest {

    @Test
    fun normalizeList_dedupesCaseInsensitiveTurkish()
    {
        assertEquals(
            listOf("Okul", "telefon"),
            TaskTagRules.normalizeList(listOf(" Okul ", "telefon", "OKUL", "  ")),
        )
    }

    @Test
    fun matchesAll_requiresEverySelectedTag()
    {
        val tags = listOf("telefon", "okul")
        assertTrue(TaskTagRules.matchesAll(tags, listOf("telefon", "Okul")))
        assertFalse(TaskTagRules.matchesAll(tags, listOf("telefon", "ev")))
        assertTrue(TaskTagRules.matchesAll(tags, emptyList()))
    }

    @Test
    fun mergeInList_collapsesBothTagsWithoutDuplicating()
    {
        assertEquals(
            listOf("okul"),
            TaskTagRules.mergeInList(
                tags = listOf("telefon", "okul"),
                from = "telefon",
                into = "okul",
            ),
        )
    }

    @Test
    fun mergeAcrossTasks_updatesLabelsWithoutCreatingTasks()
    {
        val a = sampleTask(1, listOf("telefon", "okul"))
        val b = sampleTask(2, listOf("Telefon"))
        val c = sampleTask(3, listOf("ev"))

        val result = TaskTagRules.mergeAcrossTasks(
            tasks = listOf(a, b, c),
            from = "telefon",
            into = "okul",
        )!!

        assertEquals(2, result.affectedCount)
        assertEquals(2, result.updatedTasks.size)
        assertEquals(listOf("okul"), result.updatedTasks.find { it.id == 1L }!!.tags)
        assertEquals(listOf("okul"), result.updatedTasks.find { it.id == 2L }!!.tags)
        assertNull(
            TaskTagRules.mergeAcrossTasks(
                tasks = listOf(a, b, c),
                from = "okul",
                into = "Okul",
            ),
        )
    }

    @Test
    fun catalog_listsUniqueSortedTags()
    {
        val tasks = listOf(
            sampleTask(1, listOf("okul", "telefon")),
            sampleTask(2, listOf("Ev", "OKUL")),
        )
        assertEquals(listOf("Ev", "okul", "telefon"), TaskTagRules.catalog(tasks))
    }

    @Test
    fun add_respectsMaxTags()
    {
        val full = (1..TaskTagRules.MAX_TAGS_PER_TASK).map { "t$it" }
        assertEquals(full, TaskTagRules.add(full, "extra"))
    }

    private fun sampleTask(id: Long, tags: List<String>): Task = Task(
        id = id,
        title = "t$id",
        date = LocalDate.of(2026, 3, 14),
        categoryId = 1L,
        kind = LifeItemKind.TASK,
        tags = tags,
    )
}
