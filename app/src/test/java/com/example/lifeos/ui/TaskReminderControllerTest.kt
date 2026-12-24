package com.example.lifeos.ui

import androidx.lifecycle.SavedStateHandle
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.Task
import com.example.lifeos.notification.AlarmScheduleResult
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class TaskReminderControllerTest {
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Unconfined + CoroutineExceptionHandler { _, _ -> },
    )
    private val savedState = SavedStateHandle()
    private val repository = FakeTaskRepository().apply {
        tasks += Task(id = 7, title = "Su iç", categoryId = 1)
    }
    private val scheduled = mutableListOf<Pair<Long, Long>>()
    private var schedule: () -> AlarmScheduleResult = { AlarmScheduleResult.Scheduled }

    private fun controller() = TaskReminderController(
        taskRepository = repository,
        savedStateHandle = savedState,
        scope = scope,
        observeReminder = { flowOf(null) },
        scheduleReminder = { task, millis ->
            scheduled += task.id to millis
            schedule()
        },
    )

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun openTaskSurvivesRecreationUnderTheSameKey() {
        controller().setReminderDialog(7)

        assertEquals(7L, savedState.get<Long>("reminderTaskId"))
        assertEquals(7L, controller().taskId.value)
    }

    @Test
    fun rejectedReminderShowsErrorAndCanBeRetried() {
        val controller = controller()
        controller.setReminderDialog(7)
        schedule = { AlarmScheduleResult.SkippedPastTime }

        controller.setReminder(10)
        assertEquals(AlarmScheduleResult.SkippedPastTime, controller.error.value)
        assertFalse(controller.saving.value)

        schedule = { AlarmScheduleResult.Scheduled }
        controller.setReminder(20)
        assertNull(controller.error.value)
        assertFalse(controller.saving.value)
        assertEquals(listOf(7L to 10L, 7L to 20L), scheduled)
    }

    @Test
    fun missingTaskIsReportedAsSkippedAndClosingClearsTheError() {
        val controller = controller()
        controller.setReminderDialog(99)

        controller.setReminder(10)
        assertEquals(AlarmScheduleResult.Skipped, controller.error.value)

        controller.setReminderDialog(null)
        assertNull(controller.error.value)
        assertNull(controller.taskId.value)
    }

    @Test
    fun unexpectedFailureReleasesSaving() {
        val controller = controller()
        controller.setReminderDialog(7)
        schedule = { error("alarm") }

        controller.setReminder(10)
        assertFalse(controller.saving.value)

        schedule = { AlarmScheduleResult.Scheduled }
        controller.setReminder(20)
        assertEquals(2, scheduled.size)
    }
}
