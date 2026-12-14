package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WriteAttemptRulesTest {

    private val date = LocalDate.of(2026, 3, 10)

    @Test
    fun taskFingerprint_trimsTitleAndIncludesIdentityFields() {
        val a = WriteAttemptRules.taskFingerprint(
            title = "  Ara  ",
            date = date,
            kind = LifeItemKind.TASK,
            categoryId = 1L,
        )
        val b = WriteAttemptRules.taskFingerprint(
            title = "Ara",
            date = date,
            kind = LifeItemKind.TASK,
            categoryId = 1L,
        )
        assertEquals(a, b)
    }

    @Test
    fun taskFingerprint_differsWhenKindOrCategoryChanges() {
        val base = WriteAttemptRules.taskFingerprint(
            title = "Ara",
            date = date,
            kind = LifeItemKind.TASK,
            categoryId = 1L,
        )
        assertFalse(
            base == WriteAttemptRules.taskFingerprint(
                title = "Ara",
                date = date,
                kind = LifeItemKind.HABIT,
                categoryId = 1L,
            ),
        )
        assertFalse(
            base == WriteAttemptRules.taskFingerprint(
                title = "Ara",
                date = date,
                kind = LifeItemKind.TASK,
                categoryId = 2L,
            ),
        )
    }

    @Test
    fun matchesPending_requiresSameFingerprintAndPositiveId() {
        val fp = WriteAttemptRules.taskFingerprint(
            title = "Ara",
            date = date,
            kind = LifeItemKind.TASK,
            categoryId = 1L,
        )
        assertTrue(WriteAttemptRules.matchesPending(fp, 9L, fp))
        assertFalse(WriteAttemptRules.matchesPending(fp, null, fp))
        assertFalse(WriteAttemptRules.matchesPending(fp, 0L, fp))
        assertFalse(WriteAttemptRules.matchesPending(null, 9L, fp))
        assertFalse(WriteAttemptRules.matchesPending(fp, 9L, fp + "x"))
    }
}
