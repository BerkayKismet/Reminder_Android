package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.ocr.ReceiptTextRecognizer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ParseReceiptImageUseCaseTest {

    @Test
    fun parsesRecognizedReceiptText() = runBlocking {
        val useCase = ParseReceiptImageUseCase(
            recognizer = FakeRecognizer(
                """
                Bakkal
                TOPLAM 45,00 TL
                """.trimIndent(),
            ),
        )

        val (rawText, amountMinor, currencyCode, merchant, loggedAt, note) = useCase(
            "content://receipt/1",
            today = LocalDate.of(2026, 3, 10),
        )

        assertTrue(rawText.contains("TOPLAM"))
        assertEquals(4500L, amountMinor)
        assertEquals("TRY", currencyCode)
        assertEquals("Bakkal", merchant)
        assertEquals(LocalDate.of(2026, 3, 10), loggedAt)
        assertNull(note)
    }

    @Test
    fun keepsNullAmountWhenTextHasNoTotal() = runBlocking {
        val useCase = ParseReceiptImageUseCase(FakeRecognizer("sadece başlık"))

        val (rawText, amountMinor, currencyCode, merchant, loggedAt, note) = useCase(
            "content://receipt/2",
            today = LocalDate.of(2026, 1, 1),
        )

        assertEquals("sadece başlık", rawText)
        assertNull(amountMinor)
        assertEquals("TRY", currencyCode)
        assertEquals("sadece başlık", merchant)
        assertEquals(LocalDate.of(2026, 1, 1), loggedAt)
        assertNull(note)
    }

    private class FakeRecognizer(
        private val text: String,
    ) : ReceiptTextRecognizer {
        override suspend fun recognizeText(imageUri: String): String = text
    }
}
