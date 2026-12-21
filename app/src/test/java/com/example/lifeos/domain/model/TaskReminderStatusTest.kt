package com.example.lifeos.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskReminderStatusTest {
    private val task = Task(id = 42, title = "Görev", categoryId = 1)
    private val now = 1_800_000_000_000L

    @Test
    fun futureOneTimeReminderDoesNotRequireAnExistingSchedule() {
        assertNull(task.copy(hasNotification = false).oneTimeReminderRejection(now + 60_000L, now))
    }

    @Test
    fun pastAndCurrentTimesAreRejectedAndFutureTimeCanBeRetried() {
        assertEquals(TaskReminderReason.PAST_TIME, task.oneTimeReminderRejection(now - 1L, now))
        assertEquals(TaskReminderReason.PAST_TIME, task.oneTimeReminderRejection(now, now))
        assertNull(task.oneTimeReminderRejection(now + 60_000L, now))
    }

    @Test
    fun inactiveItemsCannotBeScheduled() {
        val inactive = listOf(
            task.copy(isCompleted = true),
            task.copy(isArchived = true),
            task.copy(deletedAt = now),
            task.copy(isSkipped = true),
            task.copy(id = 0),
        )
        inactive.forEach {
            assertEquals(TaskReminderReason.TASK_INACTIVE, it.oneTimeReminderRejection(now + 60_000L, now))
        }
    }
}
