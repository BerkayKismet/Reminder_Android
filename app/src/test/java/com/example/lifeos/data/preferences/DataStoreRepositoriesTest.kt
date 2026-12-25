package com.example.lifeos.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.lifeos.domain.model.FocusSession
import com.example.lifeos.domain.model.JournalEditorDraft
import com.example.lifeos.domain.model.SavedView
import com.example.lifeos.domain.model.TaskTemplate
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * `preferencesDataStore` süreç boyunca tek örnektir; her test kendi yazdığını siler ve
 * başka testin bıraktığı veriye güvenmez.
 */
@RunWith(RobolectricTestRunner::class)
class DataStoreRepositoriesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun focusSessionIsStoredAndCleared() = runBlocking {
        val repository = DefaultFocusSessionRepository(context)
        val session = FocusSession(taskId = 4, remainingWhenPausedMillis = 60_000, endsAtMillis = 90_000)

        repository.update { session }
        assertEquals(session.taskId, repository.session.first()?.taskId)
        assertEquals(session.endsAtMillis, repository.session.first()?.endsAtMillis)

        repository.update { null }
        assertNull(repository.session.first())
    }

    @Test
    fun journalDraftIsStoredAndCleared() = runBlocking {
        val repository = DefaultEditorDraftRepository(context)
        val draft = JournalEditorDraft(1, LocalDate.of(2026, 5, 4), "taslak", 10)

        repository.saveJournalDraft(draft)
        assertEquals(draft, repository.journalDraft.first())

        repository.clearJournalDraft()
        assertNull(repository.journalDraft.first())
    }

    @Test
    fun savedViewIsUpdatedInPlaceAndDeleted() = runBlocking {
        val repository = DefaultSavedViewRepository(context)
        val view = SavedView(id = "v1", name = "Açık işler", openOnly = true)

        repository.saveView(view)
        repository.saveView(view.copy(showStarredOnly = true))
        assertEquals(listOf(view.copy(showStarredOnly = true)), repository.viewsFlow.first())

        repository.deleteView("v1")
        assertEquals(emptyList<SavedView>(), repository.viewsFlow.first())
    }

    @Test
    fun taskTemplateIsSavedAndDeleted() = runBlocking {
        val repository = DefaultTaskTemplateRepository(context)
        val template = TaskTemplate(id = "t1", name = "Rapor", title = "Rapor yaz", subtaskTitles = listOf("Taslak"))

        repository.saveTemplate(template)
        assertEquals(template, repository.templatesFlow.first().single { it.id == "t1" })

        repository.deleteTemplate("t1")
        assertNull(repository.templatesFlow.first().find { it.id == "t1" })
    }

    @Test
    fun blankJournalQuestionsRemoveTheTemplate() = runBlocking {
        val repository = DefaultJournalTemplateRepository(context)

        repository.saveQuestions("Bugün ne öğrendim?")
        assertEquals("Bugün ne öğrendim?", repository.getQuestions())

        repository.saveQuestions("  ")
        assertEquals("", repository.getQuestions())
    }
}
