package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultilineAddRulesTest {

    @Test
    fun splitNonBlankLines_skipsEmptyAndWhitespace() {
        val raw = "süt\n\n  ekmek  \n\n\tyumurta\n"
        assertEquals(
            listOf("süt", "ekmek", "yumurta"),
            MultilineAddRules.splitNonBlankLines(raw),
        )
        assertTrue(MultilineAddRules.hasMultipleEntries(raw))
        assertFalse(MultilineAddRules.hasMultipleEntries("tek satır"))
        assertFalse(MultilineAddRules.hasMultipleEntries("tek\n\n"))
    }

    @Test
    fun startPreview_requiresAtLeastTwoEntries() {
        assertNull(MultilineAddRules.startPreview("yalnız"))
        assertNull(MultilineAddRules.startPreview("a\n\n"))
        val preview = MultilineAddRules.startPreview("a\nb\nc")!!
        assertEquals(3, preview.lines.size)
        assertEquals(listOf("a", "b", "c"), preview.usableTitles)
        assertTrue(preview.canConfirm)
    }

    @Test
    fun updateLine_keepsBlankLineForCorrectionWithoutLosingOthers() {
        val preview = MultilineAddRules.startPreview("süt\nekmek\nyumurta")!!
        val middleId = preview.lines[1].id
        val cleared = MultilineAddRules.updateLine(preview, middleId, "   ")
        assertEquals(3, cleared.lines.size)
        assertEquals(1, cleared.blankLineCount)
        assertEquals(listOf("süt", "yumurta"), cleared.usableTitles)
        assertTrue(cleared.canConfirm)

        val fixed = MultilineAddRules.updateLine(cleared, middleId, "peynir")
        assertEquals(listOf("süt", "peynir", "yumurta"), fixed.usableTitles)
        assertEquals(0, fixed.blankLineCount)
    }

    @Test
    fun restoreSourceText_returnsOriginalPaste() {
        val raw = "bir\niki\n"
        val preview = MultilineAddRules.startPreview(raw)!!
        val edited = MultilineAddRules.updateLine(
            preview,
            preview.lines.first().id,
            "değişti",
        )
        assertEquals(raw, MultilineAddRules.restoreSourceText(edited))
    }

    @Test
    fun planSeparateTasks_skipsBlankEditedLines() {
        val preview = MultilineAddRules.startPreview("a\nb\nc")!!
        val withBlank = MultilineAddRules.updateLine(
            preview,
            preview.lines[1].id,
            "",
        )
        assertEquals(
            listOf("a", "c"),
            MultilineAddRules.planSeparateTasks(withBlank),
        )
    }

    @Test
    fun planChecklist_firstLineTitleRestSubtasks() {
        val preview = MultilineAddRules.startPreview(
            "Alışveriş\nsüt\nekmek",
            mode = MultilineAddMode.CHECKLIST,
        )!!
        val plan = MultilineAddRules.planChecklist(preview)!!
        assertEquals("Alışveriş", plan.title)
        assertEquals(listOf("süt", "ekmek"), plan.subtasks.map { it.title })
    }

    @Test
    fun planChecklist_singleUsableLine_hasNoSubtasks() {
        val preview = MultilineAddRules.startPreview("a\nb")!!
        val onlyFirst = MultilineAddRules.updateLine(
            preview,
            preview.lines[1].id,
            "",
        )
        // canConfirm still true with one usable title in checklist mode
        assertTrue(onlyFirst.canConfirm)
        val plan = MultilineAddRules.planChecklist(
            MultilineAddRules.setMode(onlyFirst, MultilineAddMode.CHECKLIST),
        )!!
        assertEquals("a", plan.title)
        assertTrue(plan.subtasks.isEmpty())
    }

    @Test
    fun canConfirm_falseWhenAllLinesCleared() {
        var preview = MultilineAddRules.startPreview("a\nb")!!
        preview = MultilineAddRules.updateLine(preview, preview.lines[0].id, "")
        preview = MultilineAddRules.updateLine(preview, preview.lines[1].id, "")
        assertFalse(preview.canConfirm)
        assertNull(MultilineAddRules.planChecklist(preview))
        assertTrue(MultilineAddRules.planSeparateTasks(preview).isEmpty())
    }
}
