package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * QuickAdd parse özeti — kısmi/başarılı ipuçlarını kullanıcıya göstermek için.
 * Tarih ipucu yoksa [usedDateFallback] true (sessiz yanlış tarih yok).
 */
data class QuickAddParseSummary(
    val title: String,
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val kind: LifeItemKind? = null,
    val relativeHours: Long? = null,
    val personMention: String? = null,
    val placeKey: String? = null,
    /** Tarih metinden gelmedi; preset / seçili gün kullanılacak. */
    val usedDateFallback: Boolean = true,
) {
    val hasCues: Boolean
        get() = (date != null) ||
            (time != null) ||
            (relativeHours != null) ||
            (kind != null) ||
            !personMention.isNullOrBlank() ||
            !placeKey.isNullOrBlank()

    fun chipLabels(locale: Locale = Locale.forLanguageTag("tr")): List<String> {
        val dateFmt = DateTimeFormatter.ofPattern("d MMM", locale)
        return buildList {
            kind?.let { add(kindChip(it)) }
            when {
                relativeHours != null -> add("${relativeHours}s sonra")
                date != null -> add(date.format(dateFmt))
            }
            time?.let { add(it.format(DateTimeFormatter.ofPattern("HH:mm"))) }
            placeKey?.let { key ->
                add(
                    when (key) {
                        "home" -> "Ev"
                        "work" -> "İş"
                        else -> key
                    },
                )
            }
            personMention?.takeIf { it.isNotBlank() }?.let { add("@$it") }
            title.trim().takeIf { it.isNotEmpty() }?.let(::add)
        }
    }

    fun summaryLine(locale: Locale = Locale.forLanguageTag("tr")): String =
        chipLabels(locale).joinToString(" · ")

    private fun kindChip(kind: LifeItemKind): String = when (kind) {
        LifeItemKind.HABIT -> "Alışkanlık"
        LifeItemKind.EVENT -> "Etkinlik"
        LifeItemKind.NOTE -> "Not"
        LifeItemKind.REMINDER -> "Hatırlatma"
        LifeItemKind.TASK -> "Görev"
    }

    companion object {
        fun fromParsed(parsed: QuickAddTextParser.Result): QuickAddParseSummary {
            val hasDateCue = parsed.date != null || parsed.relativeHours != null
            return QuickAddParseSummary(
                title = parsed.title.trim(),
                date = parsed.date,
                time = parsed.time,
                kind = parsed.kind,
                relativeHours = parsed.relativeHours,
                personMention = parsed.personMention,
                placeKey = parsed.placeKey,
                usedDateFallback = !hasDateCue,
            )
        }

        fun preview(raw: String, today: LocalDate = LocalDate.now()): QuickAddParseSummary {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                return QuickAddParseSummary(title = "", usedDateFallback = true)
            }
            return fromParsed(QuickAddTextParser.parse(trimmed, today))
        }
    }
}
