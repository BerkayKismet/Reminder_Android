package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * QuickAdd parse özeti — kısmi/başarılı ipuçlarını kullanıcıya göstermek için (T4).
 * Tarih ipucu yoksa [usedDateFallback] true (sessiz yanlış tarih yok).
 * Chip’e dokununca ilgili [QuickAddCueKind] yok sayılarak ifade başlıkta kalır.
 */
data class QuickAddParseSummary(
    val title: String,
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val kind: LifeItemKind? = null,
    val relativeHours: Long? = null,
    val durationMinutes: Int? = null,
    val weekDays: Set<DayOfWeek> = emptySet(),
    val isRecurring: Boolean = false,
    val personMention: String? = null,
    val placeKey: String? = null,
    /** Tarih metinden gelmedi; preset / seçili gün kullanılacak. */
    val usedDateFallback: Boolean = true,
    val ignoredKinds: Set<QuickAddCueKind> = emptySet(),
) {
    val hasCues: Boolean
        get() = (date != null) ||
            (time != null) ||
            (relativeHours != null) ||
            (durationMinutes != null) ||
            weekDays.isNotEmpty() ||
            (kind != null) ||
            !personMention.isNullOrBlank() ||
            !placeKey.isNullOrBlank()

    fun cueChips(locale: Locale = Locale.forLanguageTag("tr")): List<QuickAddCueChip> {
        val dateFmt = DateTimeFormatter.ofPattern("d MMM", locale)
        return buildList {
            kind?.let { add(QuickAddCueChip(QuickAddCueKind.KIND, kindChip(it))) }
            when {
                weekDays.isNotEmpty() -> add(
                    QuickAddCueChip(
                        kind = QuickAddCueKind.WEEKDAYS,
                        label = FlexibleRepeatRules.chipLabel(weekDays, isRecurring, locale),
                    ),
                )
                relativeHours != null -> add(
                    QuickAddCueChip(QuickAddCueKind.RELATIVE_HOURS, "${relativeHours}s sonra"),
                )
                date != null -> add(
                    QuickAddCueChip(QuickAddCueKind.DATE, date.format(dateFmt)),
                )
            }
            time?.let {
                add(
                    QuickAddCueChip(
                        QuickAddCueKind.TIME,
                        it.format(DateTimeFormatter.ofPattern("HH:mm")),
                    ),
                )
            }
            durationMinutes?.let { minutes ->
                add(QuickAddCueChip(QuickAddCueKind.DURATION, durationLabel(minutes)))
            }
            placeKey?.let { key ->
                add(
                    QuickAddCueChip(
                        QuickAddCueKind.PLACE,
                        when (key) {
                            "home" -> "Ev"
                            "work" -> "İş"
                            else -> key
                        },
                    ),
                )
            }
            personMention?.takeIf { it.isNotBlank() }?.let {
                add(QuickAddCueChip(QuickAddCueKind.PERSON, "@$it"))
            }
            title.trim().takeIf { it.isNotEmpty() }?.let { resolvedTitle ->
                add(
                    QuickAddCueChip(
                        kind = QuickAddCueKind.TITLE,
                        label = resolvedTitle,
                        dismissible = false,
                    ),
                )
            }
        }
    }

    fun chipLabels(locale: Locale = Locale.forLanguageTag("tr")): List<String> =
        cueChips(locale).map { it.label }

    fun summaryLine(locale: Locale = Locale.forLanguageTag("tr")): String =
        chipLabels(locale).joinToString(" · ")

    private fun kindChip(kind: LifeItemKind): String = when (kind) {
        LifeItemKind.HABIT -> "Alışkanlık"
        LifeItemKind.EVENT -> "Etkinlik"
        LifeItemKind.NOTE -> "Not"
        LifeItemKind.REMINDER -> "Hatırlatma"
        LifeItemKind.TASK -> "Görev"
    }

    private fun durationLabel(minutes: Int): String = when {
        minutes % 60 == 0 && minutes >= 60 -> "${minutes / 60} sa"
        minutes >= 60 -> "${minutes / 60} sa ${minutes % 60} dk"
        else -> "$minutes dk"
    }

    companion object {
        fun fromParsed(
            parsed: QuickAddTextParser.Result,
            ignoredKinds: Set<QuickAddCueKind> = emptySet(),
        ): QuickAddParseSummary {
            val hasDateCue = parsed.date != null ||
                parsed.relativeHours != null ||
                parsed.weekDays.isNotEmpty()
            return QuickAddParseSummary(
                title = parsed.title.trim(),
                date = parsed.date,
                time = parsed.time,
                kind = parsed.kind,
                relativeHours = parsed.relativeHours,
                durationMinutes = parsed.durationMinutes,
                weekDays = parsed.weekDays,
                isRecurring = parsed.isRecurring,
                personMention = parsed.personMention,
                placeKey = parsed.placeKey,
                usedDateFallback = !hasDateCue,
                ignoredKinds = ignoredKinds,
            )
        }

        fun preview(
            raw: String,
            today: LocalDate = LocalDate.now(),
            ignoredKinds: Set<QuickAddCueKind> = emptySet(),
        ): QuickAddParseSummary {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                return QuickAddParseSummary(
                    title = "",
                    usedDateFallback = true,
                    ignoredKinds = ignoredKinds,
                )
            }
            return fromParsed(
                QuickAddTextParser.parse(trimmed, today, ignoredKinds),
                ignoredKinds,
            )
        }
    }
}
