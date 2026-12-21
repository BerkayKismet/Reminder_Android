package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.IcsImporter
import com.example.lifeos.domain.backup.IcsImportResult
import com.example.lifeos.domain.backup.IcsImportStatus
import com.example.lifeos.domain.backup.previewIcsImport
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplyIcsImportUseCaseTest {
    private val repository = FakeTaskRepository()
    private val apply = ApplyIcsImportUseCase(repository)

    @Test
    fun previewDoesNotWriteAndReopeningConfirmedFileDoesNotAddCopies() = runBlocking {
        val events = IcsImporter.parse(event("meeting", "Meeting") + event("meeting", "Meeting"))
        val preview = previewIcsImport(events, repository.getAllTasks())
        assertEquals(listOf(IcsImportStatus.NEW, IcsImportStatus.DUPLICATE), preview.entries.map { it.status })
        assertTrue(repository.getAllTasks().isEmpty())

        val saved = apply(preview, categoryId = 2) as IcsImportResult.Applied
        assertEquals(1, saved.tasks.size)
        val reopened = previewIcsImport(events, repository.getAllTasks())
        assertTrue(reopened.entries.all { it.status == IcsImportStatus.DUPLICATE })
        assertTrue((apply(reopened, categoryId = 2) as IcsImportResult.Applied).tasks.isEmpty())
        assertEquals(1, repository.getAllTasks().size)
    }

    @Test
    fun changedUidUpdatesExistingEventAndKeepsLocalMetadata() = runBlocking {
        val original = IcsImporter.parse(event("meeting", "Meeting"))
        val first = apply(previewIcsImport(original, emptyList()), categoryId = 2) as IcsImportResult.Applied
        val saved = first.tasks.single().copy(isStarred = true, hasNotification = false)
        repository.updateTask(saved)

        val events = IcsImporter.parse(
            event("meeting", "Moved meeting", "110000") +
                event("second", "Second") + event("second", "Second"),
        )
        val preview = previewIcsImport(events, repository.getAllTasks())
        assertEquals(
            listOf(IcsImportStatus.CHANGED, IcsImportStatus.NEW, IcsImportStatus.DUPLICATE),
            preview.entries.map { it.status },
        )
        assertEquals(saved, repository.getTaskById(saved.id))

        apply(preview, categoryId = 3)
        assertEquals(
            saved.copy(title = "Moved meeting", planTime = LocalTime.of(11, 0), notificationTime = LocalTime.of(11, 0)),
            repository.getTaskById(saved.id),
        )
        assertEquals(2, repository.getAllTasks().size)
    }

    @Test
    fun stalePreviewRequiresAnotherConfirmationWithoutWritingAnything() = runBlocking {
        val events = IcsImporter.parse(event("meeting", "Original"))
        val stale = previewIcsImport(events, emptyList())
        apply(stale, categoryId = 2)
        val local = repository.getAllTasks().single().copy(title = "Edited since preview")
        repository.updateTask(local)

        val result = apply(stale, categoryId = 2) as IcsImportResult.ReviewAgain
        assertEquals(IcsImportStatus.CHANGED, result.preview.entries.single().status)
        assertEquals(listOf(local), repository.getAllTasks())
        apply(result.preview, categoryId = 2)
        assertEquals("Original", repository.getAllTasks().single().title)
    }

    @Test
    fun anonymousEventsMatchByContentAndDifferentUidsRemainSeparate() = runBlocking {
        val anonymous = IcsImporter.parse(event(null, "Anonymous") + event(null, "Anonymous"))
        val preview = previewIcsImport(anonymous, emptyList())
        assertEquals(listOf(IcsImportStatus.NEW, IcsImportStatus.DUPLICATE), preview.entries.map { it.status })
        apply(preview, categoryId = 2)
        assertTrue(previewIcsImport(anonymous, repository.getAllTasks()).entries.all {
            it.status == IcsImportStatus.DUPLICATE
        })

        val distinct = IcsImporter.parse(event("first", "Same content") + event("second", "Same content"))
        val result = apply(previewIcsImport(distinct, repository.getAllTasks()), categoryId = 2)
            as IcsImportResult.Applied
        assertEquals(2, result.tasks.size)
    }

    @Test
    fun legacyUtcImportMatchesTheStoredLocalTime() {
        val events = IcsImporter.parse(event("meeting", "Meeting", "090000Z"))
        val legacy = Task(
            id = 1L,
            title = "Meeting",
            date = events.single().date,
            planTime = LocalTime.of(12, 0),
            notificationTime = LocalTime.of(12, 0),
            categoryId = 2L,
            kind = LifeItemKind.EVENT,
        )
        val preview = previewIcsImport(events, listOf(legacy), ZoneId.of("Europe/Istanbul"))
        assertEquals(IcsImportStatus.DUPLICATE, preview.entries.single().status)
    }

    @Test
    fun trashedEventIsNotResurrectedByReimport() = runBlocking {
        val events = IcsImporter.parse(event("meeting", "Original"))
        apply(previewIcsImport(events, emptyList()), categoryId = 2)
        repository.deleteTask(repository.getAllTasks().single())
        val changed = IcsImporter.parse(event("meeting", "Moved meeting"))
        assertEquals(
            IcsImportStatus.DUPLICATE,
            previewIcsImport(changed, repository.getAllTasks()).entries.single().status,
        )
    }

    private fun event(uid: String?, title: String, time: String = "090000"): String = buildString {
        appendLine("BEGIN:VEVENT")
        uid?.let { appendLine("UID:$it") }
        appendLine("SUMMARY:$title")
        appendLine("DTSTART:20261210T$time")
        appendLine("END:VEVENT")
    }
}
