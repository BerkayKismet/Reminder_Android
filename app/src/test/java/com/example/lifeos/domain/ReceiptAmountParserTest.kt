package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ReceiptAmountParserTest {

    @Test
    fun parsesLabeledTotalWithComma() {
        val draft = ReceiptAmountParser.parse(
            rawText = """
                Market X
                KDV 20%
                TOPLAM 125,50 TL
            """.trimIndent(),
            today = LocalDate.of(2026, 3, 10),
        )
        assertEquals(12550L, draft.amountMinor)
        assertEquals("TRY", draft.currencyCode)
        assertEquals("Market X", draft.merchant)
    }

    @Test
    fun parseMoneyToMinorDotDecimal() {
        assertEquals(1999L, ReceiptAmountParser.parseMoneyToMinor("19.99"))
    }

    @Test
    fun emptyTextYieldsNullAmount() {
        val draft = ReceiptAmountParser.parse("", today = LocalDate.of(2026, 1, 1))
        assertNull(draft.amountMinor)
    }
}
