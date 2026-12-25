package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.domain.TaskPlanningRules.Suggestion
import com.example.lifeos.domain.model.Task
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupTaskPlanningTest {
    @Test
    fun workPartLinksAndMutedSuggestionsRoundTrip() {
        val source = Task(id = 1, title = "Report", categoryId = 1, mutedPlanningSuggestion = Suggestion.CHANGE_TIME.name)
        val part = Task(id = 2, title = "Report (1/2)", categoryId = 1, workPartSourceId = source.id)
        val tasks = listOf(source, part)

        assertEquals(tasks, BackupTaskJson.tasksFrom(BackupTaskJson.tasksToJson(tasks)))
    }

    @Test
    fun olderBackupHasNoPlanningMetadata() {
        val raw = JSONArray("""[{"id":1,"title":"Report","categoryId":1}]""")
        val restored = BackupTaskJson.tasksFrom(raw).single()

        assertNull(restored.workPartSourceId)
        assertNull(restored.mutedPlanningSuggestion)
    }
}
