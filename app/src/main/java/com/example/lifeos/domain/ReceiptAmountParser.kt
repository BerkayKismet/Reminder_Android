package com.example.lifeos.domain

import com.example.lifeos.domain.model.ReceiptOcrDraft
import java.time.LocalDate
import java.util.Locale

/**
 * Fiş metninden tutar / mağaza çıkarımı (heuristic; kullanıcı onayı zorunlu).
 */
object ReceiptAmountParser {
    private val amountLineRegex = Regex(
        pattern = "(?i)(?:toplam|total|tutar|ödenecek|amount|sum)[^\\d]{0,24}" +
            "([\\d]{1,3}(?:[.,\\s]\\d{3})*[.,]\\d{2}|[\\d]+[.,]\\d{2}|[\\d]+)",
    )
    private val looseAmountRegex = Regex(
        pattern = "([\\d]{1,3}(?:[.,]\\d{3})*[.,]\\d{2})",
    )
    private val currencyRegex = Regex("(?i)\\b(TRY|TL|USD|EUR|GBP)\\b")

    fun parse(rawText: String, today: LocalDate = LocalDate.now()): ReceiptOcrDraft {
        val normalized = rawText.replace('\r', '\n').trim()
        if (normalized.isEmpty()) {
            return ReceiptOcrDraft(rawText = rawText, loggedAt = today)
        }

        val currency = currencyRegex.find(normalized)?.groupValues?.getOrNull(1)
            ?.uppercase(Locale.ROOT)
            ?.let { if (it == "TL") "TRY" else it }
            ?: "TRY"

        val amountMinor = extractAmountMinor(normalized)
        val merchant = normalized.lineSequence()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length in 3..48 &&
                    line.any { it.isLetter() } &&
                    !line.contains(Regex("(?i)toplam|total|kdv|fis|fiş|tarih|saat"))
            }

        return ReceiptOcrDraft(
            rawText = rawText,
            amountMinor = amountMinor,
            currencyCode = currency,
            merchant = merchant,
            loggedAt = today,
            note = null,
        )
    }

    private fun extractAmountMinor(text: String): Long? {
        val fromLabeled = amountLineRegex.find(text)?.groupValues?.getOrNull(1)
        val candidate = fromLabeled
            ?: looseAmountRegex.findAll(text).lastOrNull()?.groupValues?.getOrNull(1)
            ?: return null
        return parseMoneyToMinor(candidate)
    }

    fun parseMoneyToMinor(raw: String): Long? {
        val cleaned = raw.trim().replace(" ", "")
        if (cleaned.isEmpty()) return null
        val normalized = when {
            cleaned.contains(',') && cleaned.contains('.') -> {
                // 1.234,56 → 1234.56
                cleaned.replace(".", "").replace(',', '.')
            }
            cleaned.contains(',') -> cleaned.replace(',', '.')
            else -> cleaned
        }
        val value = normalized.toDoubleOrNull() ?: return null
        if (value < 0 || value > 1_000_000_000) return null
        return Math.round(value * 100.0)
    }
}
