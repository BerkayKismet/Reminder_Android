package com.example.lifeos.data.backup

import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.model.FamilyCalendarResponse
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Notebook
import com.example.lifeos.domain.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupJsonRoundTripTest {
    @Test
    fun tasksSurviveTextRoundTrip() {
        val task = Task(
            id = 7,
            title = "Fatura",
            description = "elektrik",
            date = LocalDate.of(2026, 5, 2),
            notificationTime = LocalTime.of(8, 30),
            remindBeforeOffsets = listOf(0, 60),
            categoryId = 2,
            isStarred = true,
            isPrivate = true,
            createdAt = 100,
        )

        val text = BackupTaskJson.tasksToJson(listOf(task)).toString()

        assertEquals(listOf(task), BackupTaskJson.tasksFrom(JSONArray(text)))
    }

    @Test
    fun categoriesSurviveTextRoundTrip() {
        val categories = listOf(Category(id = 2, name = "Ev", color = 0xFF00FF00, icon = "🏠"))

        val text = BackupCatalogJson.categoriesToJson(categories).toString()

        assertEquals(categories, BackupCatalogJson.categoriesFrom(JSONArray(text)))
    }

    @Test
    fun notebooksRoundTripAndRejectDuplicateIds() {
        val notebook = Notebook(1, "Günlük")

        assertEquals(listOf(notebook), BackupNotebookJson.decode(BackupNotebookJson.encode(listOf(notebook))))
        assertEquals(emptyList<Notebook>(), BackupNotebookJson.decode(null))
        assertThrows(IllegalArgumentException::class.java) {
            BackupNotebookJson.decode(BackupNotebookJson.encode(listOf(notebook, notebook)))
        }
    }

    @Test
    fun noteLinksDropInvalidSelfAndDuplicateRows() {
        val valid = NoteLink.between(1, NoteLinkKind.PERSON, 5).toEntity()
        val array = BackupNoteLinkJson.encode(listOf(valid, valid))
            .put(JSONObject().put("noteId", 1).put("kind", "NOTE").put("targetId", 1))
            .put(JSONObject().put("noteId", 0).put("kind", "TASK").put("targetId", 2))
            .put(JSONObject().put("noteId", 1).put("kind", "YOK").put("targetId", 2))
            .put(JSONObject().put("noteId", 1).put("kind", "PERSON").put("targetId", 2).put("subtaskId", "s"))

        assertEquals(listOf(valid), BackupNoteLinkJson.decode(array))
    }

    @Test
    fun familyCalendarResponseRoundTripsAndRejectsUnknownFormat() {
        val response = FamilyCalendarResponse(
            sharingId = "123e4567-e89b-12d3-a456-426614174000",
            day = FamilyCalendarDay(LocalDate.of(2026, 5, 2), ZoneId.of("Europe/Istanbul")),
            member = "Ayşe",
            updatedAt = Instant.ofEpochMilli(1_000),
            busy = listOf(BusyMinutes(60, 120)),
        )

        val json = JSONObject(FamilyCalendarJson.encode(response).toString())

        assertEquals(response, FamilyCalendarJson.decode(json))
        assertThrows(IllegalArgumentException::class.java) {
            FamilyCalendarJson.decode(json.put("format", "baska"))
        }
    }
}
