package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupRecordJson
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.HabitCompletion
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BackupHabitAmountsTest {
    @Test
    fun roundTripPreservesAmountsAndQuickCompletion() {
        val log = HabitCompletion(
            id = 1,
            habitId = 2,
            date = LocalDate.of(2026, 12, 20),
            count = 20,
            amounts = listOf(8, 4),
            quickAmount = 8,
        )
        val exported = BackupRecordJson.habitLogsToJson(listOf(log))
        assertEquals(log, BackupRecordJson.habitLogsFrom(exported).single())
        assertEquals(log, log.toEntity().toDomain())
    }

    @Test
    fun legacyBackupKeepsRecordedTotal() {
        val legacy = JSONArray("""[{"habitId":2,"date":"2026-12-20","count":8}]""")
        val log = BackupRecordJson.habitLogsFrom(legacy).single()
        assertEquals(8, log.count)
        assertEquals(emptyList<Int>(), log.amounts)
        assertEquals(0, log.quickAmount)
    }
}
