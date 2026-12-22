package com.example.lifeos.data.preferences

import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AreaDigestQueueTest {
    private val task = Task(
        id = 3,
        title = "Özel başlık",
        categoryId = 7,
        createdAt = 42,
        date = LocalDate.of(2026, 12, 22),
    )
    private val entry = AreaDigestQueue.Entry(7, 3, "42;2026-12-22;09:00;[0];null", 100L)

    @Test
    fun persistsTheTriggerWithoutTheTaskTitle() {
        assertEquals(entry, AreaDigestQueue.Entry.decode(entry.encode()))
        assertFalse(entry.encode().contains(task.title))
        assertNull(AreaDigestQueue.Entry.decode("7|3|bad"))
    }

    @Test
    fun ignoresStaleQueueEntriesForMovedOrRescheduledTasks() {
        assertTrue(entry.matches(task.copy(title = "Yeni başlık")))
        assertFalse(entry.matches(task.copy(categoryId = 8)))
        assertFalse(entry.matches(task.copy(createdAt = 43)))
        assertFalse(entry.matches(task.copy(date = task.date?.plusDays(1))))
        assertFalse(entry.matches(task.copy(notificationTime = LocalTime.of(10, 0))))
        assertFalse(entry.matches(task.copy(remindBeforeOffsets = listOf(15))))
    }
}
