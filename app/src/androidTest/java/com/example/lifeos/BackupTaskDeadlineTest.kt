package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.domain.model.Task
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BackupTaskDeadlineTest {
    private val plannedDate = LocalDate.of(2026, 3, 11)
    private val deadlineDate = LocalDate.of(2026, 3, 13)

    @Test
    fun version23TaskWithoutDeadlineKeepsItsPlanningDate() {
        val backup = JSONObject(
            """{"version":23,"tasks":[{"id":1,"title":"Teslim","date":"2026-03-11","categoryId":1}]}""",
        )

        val task = BackupTaskJson.tasksFrom(backup.getJSONArray("tasks")).single()

        assertEquals(plannedDate, task.date)
        assertNull(task.deadlineDate)
    }

    @Test
    fun taskBackupRoundTripPreservesBothDates() {
        val task = Task(
            id = 1L,
            title = "Teslim",
            date = plannedDate,
            deadlineDate = deadlineDate,
            categoryId = 1L,
        )

        val restored = BackupTaskJson.tasksFrom(BackupTaskJson.tasksToJson(listOf(task))).single()

        assertEquals(plannedDate, restored.date)
        assertEquals(deadlineDate, restored.deadlineDate)
    }
}
