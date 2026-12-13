package com.example.lifeos.ui

import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TaskShareHelperTest {

    @Test
    fun buildShareTextIncludesTitleDescriptionAndSubtasks() {
        val text = TaskShareHelper.buildShareText(
            Task(
                id = 1,
                title = "Alışveriş",
                description = "Market",
                date = LocalDate.of(2026, 3, 10),
                notificationTime = LocalTime.of(18, 0),
                hasNotification = true,
                categoryId = 1L,
                subtasks = listOf(
                    SubTask(id = "1", title = "Süt", isCompleted = true),
                    SubTask(id = "2", title = "Ekmek", isCompleted = false)
                )
            )
        )
        assertTrue(text.contains("Alışveriş"))
        assertTrue(text.contains("Market"))
        assertTrue(text.contains("☑ Süt"))
        assertTrue(text.contains("☐ Ekmek"))
    }
}
