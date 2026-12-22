package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.HabitPause
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class BackupHabitPauseTest {
    @Test
    fun backupAndRoomMappingPreservePauseHistory() {
        val start = LocalDate.of(2026, 12, 22)
        val habit = Task(title = "Reading", categoryId = 1, kind = LifeItemKind.HABIT, habitPauses = listOf(
            HabitPause(start, start.plusDays(3)),
            HabitPause(start.plusDays(7), start.plusDays(9)),
        ))
        val exported = BackupTaskJson.tasksToJson(listOf(habit))
        val restored = BackupTaskJson.tasksFrom(JSONArray(exported.toString())).single()
        assertEquals(habit.habitPauses, restored.habitPauses)
        assertEquals(habit.habitPauses, restored.toEntity().toDomain().habitPauses)
    }

    @Test
    fun legacyTaskWithoutPauseFieldRemainsActive() {
        val legacy = JSONArray("""[{"id":1,"title":"Reading","categoryId":1,"kind":"HABIT"}]""")
        assertEquals(emptyList<HabitPause>(), BackupTaskJson.tasksFrom(legacy).single().habitPauses)
    }
}
