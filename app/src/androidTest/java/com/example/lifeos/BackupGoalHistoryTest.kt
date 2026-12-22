package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupCatalogJson
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalProgressEntry
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BackupGoalHistoryTest {
    private val goal = Goal(
        id = 1,
        title = "Okuma",
        categoryId = 1,
        startDate = LocalDate.of(2026, 3, 1),
        currentValue = 3,
        metricTarget = 20,
        progressHistory = listOf(GoalProgressEntry(LocalDate.of(2026, 3, 2), 5)),
    )

    @Test
    fun oldBackupAndRoomRowKeepBaselineWithNoDatedEntries() {
        val legacyJson = JSONArray("""[{"id":1,"title":"Okuma","categoryId":1,"currentValue":3}]""")
        val restored = BackupCatalogJson.goalsFrom(legacyJson).single()
        assertEquals(3, restored.currentValue)
        assertEquals(emptyList<GoalProgressEntry>(), restored.progressHistory)

        val oldRow = goal.toEntity().copy(progressHistory = null)
        assertNull(oldRow.progressHistory)
        assertEquals(goal.copy(progressHistory = emptyList()), oldRow.toDomain())
    }

    @Test
    fun backupAndRoomRoundTripDatedEntriesAndBaseline() {
        val goals = listOf(goal)
        assertEquals(goals, BackupCatalogJson.goalsFrom(BackupCatalogJson.goalsToJson(goals)))
        assertEquals(goal, goal.toEntity().toDomain())
    }
}
