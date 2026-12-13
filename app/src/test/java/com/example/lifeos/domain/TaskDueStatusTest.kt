package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TaskDueStatusTest {

    private val today = LocalDate.of(2026, 3, 10)
    private val now = LocalTime.of(12, 0)

    @Test
    fun pastDateIsOverdue() {
        val task = sample(date = today.minusDays(1), time = LocalTime.of(9, 0))
        assertTrue(TaskDueStatus.isOverdue(task, today, now))
    }

    @Test
    fun todayPastTimeIsOverdue() {
        val task = sample(date = today, time = LocalTime.of(9, 0))
        assertTrue(TaskDueStatus.isOverdue(task, today, now))
    }

    @Test
    fun futureDateIsNotOverdue() {
        val task = sample(date = today.plusDays(1), time = LocalTime.of(9, 0))
        assertFalse(TaskDueStatus.isOverdue(task, today, now))
    }

    @Test
    fun completedIsNeverOverdue() {
        val task = sample(date = today.minusDays(1), time = LocalTime.of(9, 0))
            .copy(isCompleted = true)
        assertFalse(TaskDueStatus.isOverdue(task, today, now))
    }

    private fun sample(date: LocalDate, time: LocalTime): Task {
        return Task(
            id = 1,
            title = "Test",
            date = date,
            notificationTime = time,
            hasNotification = true,
            categoryId = 1L,
            isStarred = false
        )
    }
}
