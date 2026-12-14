package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndatedInboxRulesTest {

    private val today = LocalDate.of(2026, 3, 14)

    @Test
    fun titleOnlyTask_staysUndatedAndOutOfTimedSurfaces() {
        val task = sample(date = null)
        assertTrue(UndatedInboxRules.isUndated(task))
        assertTrue(UndatedInboxRules.belongsInUndatedInbox(task))
        assertFalse(UndatedInboxRules.canAppearInOverdue(task))
        assertFalse(UndatedInboxRules.canAppearInTimeBlocks(task))
        assertFalse(UndatedInboxRules.canScheduleTimedAlarm(task.copy(hasNotification = true)))
    }

    @Test
    fun resolvePersistedDate_keepsTaskAndNoteUndated() {
        assertNull(
            UndatedInboxRules.resolvePersistedDate(
                kind = LifeItemKind.TASK,
                requestedDate = null,
                hasContextTrigger = false,
                fallbackDate = today,
            ),
        )
        assertEquals(
            today,
            UndatedInboxRules.resolvePersistedDate(
                kind = LifeItemKind.EVENT,
                requestedDate = null,
                hasContextTrigger = false,
                fallbackDate = today,
            ),
        )
    }

    @Test
    fun undated_forcesNotificationAndRepeatOff() {
        assertFalse(
            UndatedInboxRules.shouldEnableNotification(
                kind = LifeItemKind.TASK,
                date = null,
                requestedHasNotification = true,
                isContextReminder = false,
            ),
        )
        assertFalse(UndatedInboxRules.canRepeat(date = null, requestedRepeating = true))
    }

    @Test
    fun planOntoDate_movesSameRecordWithoutRescheduleBump() {
        val undated = sample(date = null, gtdStatus = GtdStatus.INBOX)
        val planned = UndatedInboxRules.planOntoDate(undated, today)
        assertEquals(today, planned.date)
        assertEquals(GtdStatus.NEXT, planned.gtdStatus)
        assertEquals(0, planned.rescheduleCount)
        assertEquals(undated.id, planned.id)
    }

    @Test
    fun planOntoDate_datedRescheduleIncrementsCount() {
        val dated = sample(date = today.minusDays(1), rescheduleCount = 2)
        val moved = UndatedInboxRules.planOntoDate(dated, today)
        assertEquals(3, moved.rescheduleCount)
        assertEquals(today, moved.date)
    }

    private fun sample(
        date: LocalDate?,
        gtdStatus: GtdStatus = GtdStatus.INBOX,
        rescheduleCount: Int = 0,
    ): Task = Task(
        id = 7L,
        title = "Fikir",
        date = date,
        categoryId = 1L,
        gtdStatus = gtdStatus,
        rescheduleCount = rescheduleCount,
        kind = LifeItemKind.TASK,
        hasNotification = false,
    )
}
