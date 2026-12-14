package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BulkEditRulesTest {
    private val date = LocalDate.of(2026, 3, 14)

    @Test
    fun canMoveDate_allowsOpenTaskEventReminder() {
        assertTrue(BulkEditRules.canMoveDate(task(kind = LifeItemKind.TASK)))
        assertTrue(BulkEditRules.canMoveDate(task(kind = LifeItemKind.EVENT)))
        assertTrue(BulkEditRules.canMoveDate(task(kind = LifeItemKind.REMINDER)))
    }

    @Test
    fun canMoveDate_rejectsHabitNoteCompletedArchivedTrash() {
        assertFalse(BulkEditRules.canMoveDate(task(kind = LifeItemKind.HABIT)))
        assertFalse(BulkEditRules.canMoveDate(task(kind = LifeItemKind.NOTE)))
        assertFalse(BulkEditRules.canMoveDate(task(isCompleted = true)))
        assertFalse(BulkEditRules.canMoveDate(task(isArchived = true)))
        assertFalse(BulkEditRules.canMoveDate(task(deletedAt = 1L)))
    }

    @Test
    fun canMoveCategoryAndProject_allowsActiveRejectsTrash() {
        assertTrue(BulkEditRules.canMoveCategory(task()))
        assertTrue(BulkEditRules.canMoveProject(task(isArchived = true)))
        assertFalse(BulkEditRules.canMoveCategory(task(deletedAt = 1L)))
        assertFalse(BulkEditRules.canMoveProject(task(deletedAt = 1L)))
    }

    @Test
    fun selectionAfterBatch_exitsWhenAllSucceed() {
        val selection = BulkEditRules.selectionAfterBatch(
            BulkEditRules.BatchResult(succeededIds = setOf(1L, 2L)),
        )
        assertEquals(BulkEditRules.SelectionAfterBatch.Exit, selection)
    }

    @Test
    fun selectionAfterBatch_retainsOnlyFailedOnPartial() {
        val selection = BulkEditRules.selectionAfterBatch(
            BulkEditRules.BatchResult(
                succeededIds = setOf(1L),
                failedIds = setOf(2L, 3L),
            ),
        )
        assertEquals(
            BulkEditRules.SelectionAfterBatch.Retain(setOf(2L, 3L)),
            selection,
        )
    }

    @Test
    fun selectionAfterBatch_retainsAllWhenAllFail() {
        val selection = BulkEditRules.selectionAfterBatch(
            BulkEditRules.BatchResult(failedIds = setOf(9L)),
        )
        assertEquals(
            BulkEditRules.SelectionAfterBatch.Retain(setOf(9L)),
            selection,
        )
    }

    private fun task(
        kind: LifeItemKind = LifeItemKind.TASK,
        isCompleted: Boolean = false,
        isArchived: Boolean = false,
        deletedAt: Long? = null,
    ): Task = Task(
        id = 1L,
        title = "İş",
        date = date,
        categoryId = 1L,
        kind = kind,
        isCompleted = isCompleted,
        isArchived = isArchived,
        deletedAt = deletedAt,
    )
}
