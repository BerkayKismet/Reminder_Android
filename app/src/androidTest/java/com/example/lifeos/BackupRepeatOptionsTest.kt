package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BackupRepeatOptionsTest {
    @Test
    fun legacyWeeklyBackupUsesAnchorWeekdayWithNoLimits() {
        val tasks = JSONArray(
            """[{"id":1,"title":"Weekly","date":"2026-03-10","categoryId":1,"isRepeating":true,"repeatType":"WEEKLY"}]""",
        )
        val task = BackupTaskJson.tasksFrom(tasks).single()

        assertEquals(RepeatType.WEEKLY, task.repeatType)
        assertEquals(RepeatOptions(), task.repeatOptions)
    }

    @Test
    fun roundTripKeepsSelectedDaysAndBothLimits() {
        val task = Task(
            id = 1L,
            title = "Weekly",
            date = LocalDate.parse("2026-03-10"),
            categoryId = 1L,
            isRepeating = true,
            repeatType = RepeatType.WEEKLY,
            repeatOptions = RepeatOptions(
                weekDaysMask = 2 or 8,
                endDate = LocalDate.parse("2026-04-01"),
                totalOccurrences = 6,
            ),
        )
        val restored = BackupTaskJson.tasksFrom(BackupTaskJson.tasksToJson(listOf(task))).single()

        assertEquals(task.repeatType, restored.repeatType)
        assertEquals(task.repeatOptions, restored.repeatOptions)
    }

    @Test
    fun roundTripKeepsHiddenTemplateAndMovedOccurrenceMarker() {
        val origin = LocalDate.parse("2027-01-31")
        val template = Task(
            id = 1L,
            title = "Monthly",
            categoryId = 1L,
            isRepeating = true,
            repeatType = RepeatType.MONTHLY,
            repeatInterval = 1,
            seriesId = 1L,
            isSkipped = true,
            repeatOptions = RepeatOptions(
                scheduleOrigin = origin,
                scheduleFrom = origin.plusMonths(1),
                scheduleUntil = origin.plusMonths(3),
                segmentStart = origin.plusMonths(1),
            ),
        )
        val marker = template.copy(
            id = 2L, date = origin.plusMonths(1), hasNotification = false, repeatOptions = RepeatOptions(),
        )
        val rows = listOf(template, marker)

        assertEquals(rows, BackupTaskJson.tasksFrom(BackupTaskJson.tasksToJson(rows)))
    }

}
