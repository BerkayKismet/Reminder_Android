package com.example.lifeos

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.backup.BackupTaskJson
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.DecisionEntry
import com.example.lifeos.domain.model.DecisionNote
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalDate
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupDecisionNoteTest {
    @Test
    fun roomAndBackupKeepDecisionAndReviewLinks() {
        val source = Task(
            id = 10,
            title = "Tedarikçi",
            categoryId = 1,
            kind = LifeItemKind.NOTE,
            hasNotification = false,
            decisionNote = DecisionNote(
                options = "A veya B",
                rationale = "A daha hızlı",
                decisions = listOf(DecisionEntry("a", "Teklif al", "Deniz", taskId = 11)),
                reviewDate = LocalDate.of(2026, 3, 12),
                reviewTaskId = 12,
            ),
        )
        val decision = Task(id = 11, title = "Teklif al", categoryId = 1, decisionSourceId = source.id)
        val review = Task(id = 12, title = "Tekrar bak", categoryId = 1, decisionSourceId = source.id)
        val tasks = listOf(source, decision, review)

        assertEquals(tasks, tasks.map { it.toEntity().toDomain() })
        assertEquals(tasks, BackupTaskJson.tasksFrom(BackupTaskJson.tasksToJson(tasks)))
    }

    @Test
    fun olderBackupOpensWithoutDecisionMetadata() {
        val raw = JSONArray("""[{"id":1,"title":"Not","categoryId":1,"kind":"NOTE"}]""")
        val restored = BackupTaskJson.tasksFrom(raw).single()
        assertNull(restored.decisionNote)
        assertNull(restored.decisionSourceId)
    }
}
