package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DayRecoveryPlannerTest {
    private val date = LocalDate.of(2026, 12, 22)
    private val now = date.atTime(9, 0)
    private val availability = WorkAvailability(
        mapOf(WorkDay.Exception(date) to listOf(WorkWindow(9 * 60, 12 * 60), WorkWindow(13 * 60, 14 * 60))),
    )
    private val meeting = task(1, 9, 120).copy(kind = LifeItemKind.EVENT)

    @Test
    fun `extended meeting moves only selected eligible tasks and respects work windows`() {
        val selected = task(2, 10, 45)
        val pinned = task(3, 10, 15)
        val untouched = task(4, 10, 15)
        val repeating = task(5, 10, 15).copy(seriesId = 5)
        val following = task(6, 11, 60)
        val tasks = listOf(meeting, selected, pinned, untouched, repeating, following)
        val beforeExtension = tasks.map { if (it == meeting) it.copy(estimatedMinutes = 60) else it }
        val oldPreview = preview(beforeExtension, setOf(selected.id), pins = setOf(pinned.id))
        assertTrue(oldPreview.candidates.single { it.task == selected }.conflicts.none { it.id == meeting.id })

        val preview = preview(tasks, setOf(selected.id, pinned.id), pins = setOf(pinned.id))

        assertEquals(listOf(PlanInterval(date.atTime(13, 0), date.atTime(14, 0))), preview.gaps)
        assertEquals(DayRecoveryReason.PINNED, preview.unplaced[pinned.id])
        assertTrue(preview.candidates.none { it.task == repeating })
        val updates = DayRecoveryPlanner.confirmedUpdates(tasks, preview, setOf(pinned.id), now, availability)!!
        assertEquals(
            listOf(selected.copy(planTime = LocalTime.of(13, 0), notificationTime = LocalTime.of(13, 0), rescheduleCount = 1)),
            updates,
        )
    }

    @Test
    fun `open prerequisites and deadline failures are shown separately and preserve existing blocks`() {
        val prerequisite = task(3, 13, 60).copy(date = null)
        val blocked = task(2, 10, 30).copy(blockedByTaskId = prerequisite.id)
        val due = task(4, 10, 90).copy(deadlineDate = date)
        val tasks = listOf(meeting, blocked, prerequisite, due)

        val preview = preview(tasks, setOf(blocked.id, due.id))

        assertTrue(preview.placements.isEmpty())
        assertEquals(listOf(prerequisite), preview.candidates.single { it.task == blocked }.prerequisites)
        assertEquals(DayRecoveryReason.PREREQUISITE, preview.unplaced[blocked.id])
        assertEquals(DayRecoveryReason.DEADLINE, preview.unplaced[due.id])
        assertNull(DayRecoveryPlanner.confirmedUpdates(tasks, preview, emptySet(), now, availability))
    }

    @Test
    fun `stale confirmation writes nothing and refreshed preview uses the same selections`() {
        val selected = task(2, 10, 45).copy(deadlineDate = date)
        val tasks = listOf(meeting, selected)
        val preview = preview(tasks, setOf(selected.id))
        assertEquals(date.atTime(11, 0), preview.placements.single().interval.start)
        val laterMeeting = task(3, 11, 60).copy(kind = LifeItemKind.EVENT)
        val changed = tasks + laterMeeting

        assertNull(DayRecoveryPlanner.confirmedUpdates(changed, preview, emptySet(), now, availability))
        assertNull(DayRecoveryPlanner.confirmedUpdates(tasks, preview, setOf(selected.id), now, availability))
        assertNull(DayRecoveryPlanner.confirmedUpdates(tasks, preview, emptySet(), now.plusHours(2), availability))
        assertNull(DayRecoveryPlanner.confirmedUpdates(tasks, preview, emptySet(), now, WorkAvailability()))

        val refreshed = preview(changed, preview.selectedIds)
        assertEquals(preview.selectedIds, refreshed.selectedIds)
        assertEquals(date.atTime(13, 0), refreshed.placements.single().interval.start)
        assertEquals(
            selected.id,
            DayRecoveryPlanner.confirmedUpdates(changed, refreshed, emptySet(), now, availability)!!.single().id,
        )
    }

    @Test
    fun `placement skips closed days and fits independently of unplaced tasks`() {
        val office = WorkAvailability(mapOf(
            WorkDay.Weekly(date.dayOfWeek) to emptyList(),
            WorkDay.Exception(date.plusDays(1)) to emptyList(),
            WorkDay.Exception(date.plusDays(2)) to listOf(WorkWindow(600, 645)),
        ))
        val long = task(2, 10, 60).copy(deadlineDate = date.plusDays(2))
        val short = task(3, 10, 45).copy(deadlineDate = date.plusDays(2))
        val tasks = listOf(meeting, long, short)

        val preview = DayRecoveryPlanner.preview(tasks, date, setOf(long.id, short.id), emptySet(), now, 480, office)

        assertEquals(DayRecoveryReason.DEADLINE, preview.unplaced[long.id])
        assertEquals(short, preview.placements.single().task)
        assertEquals(date.plusDays(2).atTime(10, 0), preview.placements.single().interval.start)
    }

    @Test
    fun `a selected task can keep its slot when moving another task resolves the conflict`() {
        val first = task(2, 10, 30)
        val second = task(3, 10, 30)
        val morning = WorkAvailability(mapOf(WorkDay.Exception(date) to listOf(WorkWindow(570, 630))))

        val preview = DayRecoveryPlanner.preview(listOf(first, second), date, setOf(first.id, second.id), emptySet(), now, 480, morning)

        assertEquals(first, preview.placements.single().task)
        assertEquals(date.atTime(9, 30), preview.placements.single().interval.start)
        assertTrue(preview.unplaced.isEmpty())
    }

    @Test
    fun `remaining daily capacity can prevent a move despite an open time window`() {
        val due = task(2, 10, 30).copy(deadlineDate = date)
        val untimed = task(3, 12, 30).copy(planTime = null)

        val preview = DayRecoveryPlanner.preview(
            listOf(meeting, due, untimed), date, setOf(due.id), emptySet(), now, 45, WorkAvailability(),
        )

        assertTrue(preview.gaps.isNotEmpty())
        assertEquals(DayRecoveryReason.DEADLINE, preview.unplaced[due.id])
    }

    private fun preview(tasks: List<Task>, selected: Set<Long>, pins: Set<Long> = emptySet()) =
        DayRecoveryPlanner.preview(tasks, date, selected, pins, now, 480, availability)

    private fun task(id: Long, hour: Int, minutes: Int): Task {
        val time = LocalTime.of(hour, 0)
        return Task(
            id = id, title = "Task $id", categoryId = 1, date = date,
            planTime = time, notificationTime = time, estimatedMinutes = minutes,
        )
    }
}
