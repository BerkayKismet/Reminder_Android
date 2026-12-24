package com.example.lifeos.domain.model

import com.example.lifeos.domain.SharedListActivityComposer
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedTaskAssignmentTest {
    private val monday = LocalDate.of(2026, 12, 28)
    private val rotation = SharedTaskAssignment(listOf("Ada", "Deniz", "Ece"), monday)

    @Test
    fun handoffChangesOnlyItsWeekAndRotationWrapsAcrossYears() {
        val handedOff = rotation.copy(handoff = SharedTaskAssignment.WeeklyHandoff(monday, "Ece"))

        assertEquals("Ece", handedOff.assigneeOn(monday.plusDays(6)))
        assertEquals("Deniz", handedOff.assigneeOn(monday.plusWeeks(1)))
        assertEquals("Ece", handedOff.assigneeOn(monday.plusWeeks(2)))
        assertEquals("Ada", handedOff.assigneeOn(monday.plusWeeks(3)))
    }

    @Test
    fun rotationRequiresDistinctMembersAndHandoffMustBelongToRotation() {
        assertThrows(IllegalArgumentException::class.java) {
            SharedTaskAssignment(listOf("Ada", "ada"), monday)
        }
        assertThrows(IllegalArgumentException::class.java) {
            rotation.copy(handoff = SharedTaskAssignment.WeeklyHandoff(monday, "Ali"))
        }
    }

    @Test
    fun memberFilterUsesTheHandoffAndFiltersBeforeLimitingRecentItems() {
        val list = SharedList(id = 1, displayName = "Ev", inviteCode = "ABCDEFGH")
        val task = Task(id = 1, title = "Bahçe", categoryId = 1, sharedListId = 1, sharedAssignment = rotation)
        val handedOff = task.copy(sharedAssignment = rotation.copy(
            handoff = SharedTaskAssignment.WeeklyHandoff(monday, "Ece"),
        ))
        val completed = task.copy(id = 2, isCompleted = true)
        val privateTask = handedOff.copy(id = 3, isPrivate = true)
        val otherCompleted = completed.copy(
            id = 4,
            createdAt = completed.createdAt + 1,
            sharedAssignment = SharedTaskAssignment(listOf("Ada")),
        )
        val tasks = mapOf(1L to listOf(handedOff, completed, privateTask, otherCompleted))
        val thisWeek = SharedListActivityComposer.compose(listOf(list), tasks, assignee = "ece", date = monday)
        val nextWeek = SharedListActivityComposer.compose(
            listOf(list), tasks, maxRecentCompleted = 1, assignee = "Deniz", date = monday.plusWeeks(1),
        )

        assertEquals(listOf(handedOff), thisWeek.openItems.map { it.task })
        assertTrue(thisWeek.recentCompleted.isEmpty())
        assertEquals(listOf(completed), nextWeek.recentCompleted.map { it.task })
    }

    @Test
    fun conflictingHandoffsUseExistingRowResolution() {
        val row = SharedListPackage.Row("Bahçe", false, rotation)
        val base = SharedListRevision(newSharedListId(), newSharedListId(), emptySet(), row)
        val localRow = row.copy(assignment = SharedTaskAssignment(listOf("Ada")))
        val incoming = base.revise(row.copy(assignment = rotation.copy(
            handoff = SharedTaskAssignment.WeeklyHandoff(monday, "Deniz"),
        )))
        val local = SharedListLocalSnapshot(
            1, "Ev", newSharedListId(), listOf(SharedListTrackedRow(1, base)), mapOf(1L to localRow),
        )
        val change = SharedListMerge.preview(local, listOf(incoming)).changes.single()
        assertTrue(change.isConflict)
        assertEquals(incoming.row, change.resolve(SharedListChoice.INCOMING).row)
        assertEquals(localRow, change.resolve(SharedListChoice.LOCAL).row)
        assertFalse(SharedListMerge.preview(local, listOf(base)).changes.isNotEmpty())
    }
}
