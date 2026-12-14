package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TaskCopyRulesTest {

    @Test
    fun canCopy_allowsOpenAndCompletedTasks() {
        assertTrue(TaskCopyRules.canCopy(sample(isCompleted = false)))
        assertTrue(TaskCopyRules.canCopy(sample(isCompleted = true)))
    }

    @Test
    fun canCopy_rejectsTrashArchiveHabitNote() {
        assertFalse(TaskCopyRules.canCopy(sample(deletedAt = 1L)))
        assertFalse(TaskCopyRules.canCopy(sample(isArchived = true)))
        assertFalse(TaskCopyRules.canCopy(sample(kind = LifeItemKind.HABIT)))
        assertFalse(TaskCopyRules.canCopy(sample(kind = LifeItemKind.NOTE)))
    }

    @Test
    fun draftForNewDate_copiesSubtasksWithoutCompletionSeriesOrReschedule() {
        val source = sample(
            id = 42L,
            isCompleted = true,
            isRepeating = true,
            repeatInterval = 1,
            repeatType = RepeatType.WEEKLY,
            seriesId = 7L,
            rescheduleCount = 4,
            loggedMinutes = 55,
            isSkipped = true,
            subtasks = listOf(
                SubTask(id = "a", title = "Süt", isCompleted = true),
                SubTask(id = "b", title = "Ekmek", isCompleted = false),
            ),
        )
        var nextId = 0
        val draft = TaskCopyRules.draftForNewDate(
            source = source,
            targetDate = LocalDate.of(2026, 4, 2),
            manualOrder = 3,
            nowEpochMillis = 1_700_000_000_000L,
            newSubtaskId = { "new-${nextId++}" },
        )

        assertEquals(0L, draft.id)
        assertEquals(LocalDate.of(2026, 4, 2), draft.date)
        assertFalse(draft.isCompleted)
        assertFalse(draft.isRepeating)
        assertEquals(0, draft.repeatInterval)
        assertEquals(RepeatType.NONE, draft.repeatType)
        assertNull(draft.seriesId)
        assertEquals(0, draft.rescheduleCount)
        assertEquals(0, draft.loggedMinutes)
        assertFalse(draft.isSkipped)
        assertEquals(1_700_000_000_000L, draft.createdAt)
        assertEquals(3, draft.manualOrder)
        assertEquals(source.title, draft.title)
        assertEquals(source.description, draft.description)
        assertEquals(source.categoryId, draft.categoryId)
        assertEquals(
            listOf(
                SubTask(id = "new-0", title = "Süt", isCompleted = false),
                SubTask(id = "new-1", title = "Ekmek", isCompleted = false),
            ),
            draft.subtasks,
        )
    }

    private fun sample(
        id: Long = 1L,
        kind: LifeItemKind = LifeItemKind.TASK,
        isCompleted: Boolean = false,
        isRepeating: Boolean = false,
        repeatInterval: Int = 0,
        repeatType: RepeatType = RepeatType.NONE,
        seriesId: Long? = null,
        rescheduleCount: Int = 0,
        loggedMinutes: Int = 0,
        isSkipped: Boolean = false,
        isArchived: Boolean = false,
        deletedAt: Long? = null,
        subtasks: List<SubTask> = emptyList(),
    ): Task = Task(
        id = id,
        title = "Alışveriş",
        description = "Liste",
        date = LocalDate.of(2026, 3, 10),
        isCompleted = isCompleted,
        isRepeating = isRepeating,
        repeatInterval = repeatInterval,
        repeatType = repeatType,
        notificationTime = LocalTime.of(10, 0),
        hasNotification = true,
        categoryId = 2L,
        seriesId = seriesId,
        kind = kind,
        rescheduleCount = rescheduleCount,
        loggedMinutes = loggedMinutes,
        isSkipped = isSkipped,
        isArchived = isArchived,
        deletedAt = deletedAt,
        subtasks = subtasks,
    )
}
