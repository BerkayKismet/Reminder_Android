package com.example.lifeos.ui

import com.example.lifeos.notification.AlarmScheduleResult
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskScheduleUserMessageTest {

    @Test
    fun prefersSuccessWhenAnyAlarmScheduled() {
        val message = taskScheduleUserMessage(
            results = listOf(
                AlarmScheduleResult.SkippedPastTime,
                AlarmScheduleResult.Scheduled,
                AlarmScheduleResult.SkippedNoPermission,
            ),
            success = TaskUserMessage.TaskUpdated,
        )

        assertEquals(TaskUserMessage.TaskUpdated, message)
    }

    @Test
    fun reportsPermissionDeniedWhenNoScheduleAndPermissionMissing() {
        val message = taskScheduleUserMessage(
            results = listOf(
                AlarmScheduleResult.Skipped,
                AlarmScheduleResult.SkippedNoPermission,
            ),
        )

        assertEquals(TaskUserMessage.NotificationPermissionDenied, message)
    }

    @Test
    fun reportsPastTimeWhenOnlyPastSkipsRemain() {
        val message = taskScheduleUserMessage(
            results = listOf(
                AlarmScheduleResult.Skipped,
                AlarmScheduleResult.SkippedPastTime,
            ),
        )

        assertEquals(TaskUserMessage.NotificationPastTime, message)
    }

    @Test
    fun fallsBackToSuccessWhenAllSkippedWithoutReason() {
        val message = taskScheduleUserMessage(
            results = listOf(AlarmScheduleResult.Skipped),
            success = TaskUserMessage.TaskAdded,
        )

        assertEquals(TaskUserMessage.TaskAdded, message)
    }

    @Test
    fun emptyResultsKeepSuccess() {
        assertEquals(
            TaskUserMessage.TaskAdded,
            taskScheduleUserMessage(results = emptyList()),
        )
    }
}
