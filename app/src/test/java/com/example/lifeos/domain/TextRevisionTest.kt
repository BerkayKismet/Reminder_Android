package com.example.lifeos.domain

import com.example.lifeos.domain.model.RecordText
import com.example.lifeos.domain.model.TextRevision
import com.example.lifeos.domain.model.recordTextChange
import org.junit.Assert.assertEquals
import org.junit.Test

class TextRevisionTest {
    @Test
    fun restoringAnOlderNoteKeepsTheDisplacedVersion() {
        val original = RecordText(body = "first\nline", title = "First")
        val edited = RecordText(body = "", title = "Second")
        val revisions = emptyList<TextRevision>().recordTextChange(original, edited, replacedAt = 10)

        val restored = revisions.first().text
        val afterRestore = revisions.recordTextChange(edited, restored, replacedAt = 20)

        assertEquals(original, restored)
        assertEquals(listOf(TextRevision(edited, 20), TextRevision(original, 10)), afterRestore)
    }

    @Test
    fun unchangedJournalTextKeepsHistoryWithoutAddingAnEntry() {
        val current = RecordText(body = "today")
        val history = listOf(TextRevision(RecordText(body = "earlier"), replacedAt = 10))

        assertEquals(history, history.recordTextChange(current, current.copy(), replacedAt = 20))
    }
}
