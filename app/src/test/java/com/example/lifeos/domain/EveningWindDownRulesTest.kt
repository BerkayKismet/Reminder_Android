package com.example.lifeos.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class EveningWindDownRulesTest {

    private val today = LocalDate.of(2026, 12, 13)

    @Test
    fun offersAfterSixWithOpenWork() {
        assertTrue(
            EveningWindDownRules.shouldOffer(
                hasOpenWork = true,
                dismissedEpochDay = null,
                today = today,
                now = LocalTime.of(18, 0),
            ),
        )
    }

    @Test
    fun hidesBeforeSixOrWhenDismissedOrIdle() {
        assertFalse(
            EveningWindDownRules.shouldOffer(
                hasOpenWork = true,
                dismissedEpochDay = null,
                today = today,
                now = LocalTime.of(17, 59),
            ),
        )
        assertFalse(
            EveningWindDownRules.shouldOffer(
                hasOpenWork = false,
                dismissedEpochDay = null,
                today = today,
                now = LocalTime.of(20, 0),
            ),
        )
        assertFalse(
            EveningWindDownRules.shouldOffer(
                hasOpenWork = true,
                dismissedEpochDay = today.toEpochDay(),
                today = today,
                now = LocalTime.of(20, 0),
            ),
        )
    }
}
