package com.example.lifeos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedListReconciliationTest {
    private val milk = SharedListPackage.Row("Süt", false)
    private val bread = SharedListPackage.Row("Ekmek", false)
    private val first = SharedListRevision(newSharedListId(), newSharedListId(), emptySet(), milk)
    private val second = SharedListRevision(newSharedListId(), newSharedListId(), emptySet(), bread)
    private val initial = SharedListLocalSnapshot(
        1, "Alışveriş", newSharedListId(),
        listOf(SharedListTrackedRow(1, first), SharedListTrackedRow(2, second)),
        mapOf(1L to milk, 2L to bread),
    )

    @Test
    fun concurrentEditsOnDifferentRowsCanBeCombined() {
        val local = initial.copy(active = initial.active + (1L to milk.copy(isCompleted = true)))
        val changed = second.revise(bread.copy(title = "Tam buğday ekmeği"))
        val preview = SharedListMerge.preview(local, listOf(first, changed))
        val change = preview.changes.single()

        assertFalse(change.isConflict)
        assertEquals(changed, change.resolve(null))
        assertEquals(milk.copy(isCompleted = true), preview.captured.first().revision.row)
    }

    @Test
    fun editAndDeletionRequireChoiceAndOlderFilesCannotRestoreDeletedRow() {
        val deleted = initial.copy(active = mapOf(2L to bread))
        val edited = first.revise(milk.copy(title = "Yulaf sütü"))
        val preview = SharedListMerge.preview(deleted, listOf(edited, second))
        val conflict = preview.changes.single()
        assertTrue(conflict.isConflict)
        assertNull(conflict.local?.row)
        assertEquals(edited.row, conflict.incoming.row)
        assertThrows(IllegalStateException::class.java) { conflict.resolve(null) }
        assertEquals(edited.row, conflict.resolve(SharedListChoice.INCOMING).row)

        val resolved = conflict.resolve(SharedListChoice.LOCAL)
        val reconciled = deleted.copy(tracked = listOf(SharedListTrackedRow(1, resolved), initial.tracked.last()))
        assertNull(resolved.row)
        assertTrue(SharedListMerge.preview(reconciled, listOf(edited, second)).changes.isEmpty())
        assertTrue(SharedListMerge.preview(reconciled, listOf(first, second)).changes.isEmpty())
    }

    @Test
    fun receivedDeletionAndItsReplayKeepTheRowDeleted() {
        val tombstone = first.revise(null)
        val change = SharedListMerge.preview(initial, listOf(tombstone)).changes.single()
        assertFalse(change.isConflict)
        assertEquals(tombstone, change.resolve(null))

        val reconciled = initial.copy(
            tracked = listOf(SharedListTrackedRow(1, tombstone), initial.tracked.last()),
            active = mapOf(2L to bread),
        )
        assertTrue(SharedListMerge.preview(reconciled, listOf(tombstone, first)).changes.isEmpty())
    }

    @Test
    fun independentMatchingEditsJoinTheirHistoriesWithoutConflict() {
        val completed = milk.copy(isCompleted = true)
        val local = initial.copy(active = initial.active + (1L to completed))
        val incoming = first.revise(completed)
        val change = SharedListMerge.preview(local, listOf(incoming)).changes.single()

        assertFalse(change.isConflict)
        assertEquals(completed, change.resolve(null).row)
        assertEquals(setOf(first.revisionId, change.local?.revisionId, incoming.revisionId), change.resolve(null).ancestors)
    }
}
