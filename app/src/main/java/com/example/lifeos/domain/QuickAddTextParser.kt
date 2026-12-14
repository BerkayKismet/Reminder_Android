package com.example.lifeos.domain

import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SavedPlaceKeys
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Parses simple Turkish natural-language cues from quick-add text (T4).
 * Examples: "yarın 15:00 doktor", "Her salı ve perşembe 18.30 yüzme 45 dk",
 * "not: fikir", "eve gelince süt", "@anne ara".
 */
object QuickAddTextParser {

    data class Result(
        val title: String,
        val date: LocalDate? = null,
        val time: LocalTime? = null,
        val relativeHours: Long? = null,
        val durationMinutes: Int? = null,
        val weekDays: Set<DayOfWeek> = emptySet(),
        val isRecurring: Boolean = false,
        val kind: LifeItemKind? = null,
        val contextTrigger: ContextTriggerType? = null,
        val placeKey: String? = null,
        /** `@` sonrası ham etiket; kişi eşlemesi ViewModel / matcher’da. */
        val personMention: String? = null,
    )

    private val tr = Locale.forLanguageTag("tr")

    private val timeRegex = Regex(
        pattern = "\\b(?:saat\\s*)?([01]?\\d|2[0-3])(?:[:.]([0-5]\\d))?\\b",
        option = RegexOption.IGNORE_CASE,
    )
    private val relativeHoursRegex = Regex(
        pattern = "\\b(\\d{1,2})\\s*saat\\s*sonra\\b",
        option = RegexOption.IGNORE_CASE,
    )
    private val durationMinutesRegex = Regex(
        pattern = "\\b(\\d{1,3})\\s*(?:dk|dakika)\\b",
        option = RegexOption.IGNORE_CASE,
    )
    private val durationHoursRegex = Regex(
        pattern = "\\b(\\d{1,2})\\s*saat\\b",
        option = RegexOption.IGNORE_CASE,
    )
    private val personMentionRegex = Regex(
        pattern = "@([\\p{L}\\p{N}_-]{1,40})",
    )
    private val notePrefixRegex = Regex(
        pattern = "(?i)^\\s*not\\s*[:\\-]\\s*",
    )

    private val dayNames = mapOf(
        "pazartesi" to DayOfWeek.MONDAY,
        "salı" to DayOfWeek.TUESDAY,
        "sali" to DayOfWeek.TUESDAY,
        "çarşamba" to DayOfWeek.WEDNESDAY,
        "carsamba" to DayOfWeek.WEDNESDAY,
        "perşembe" to DayOfWeek.THURSDAY,
        "persembe" to DayOfWeek.THURSDAY,
        "cuma" to DayOfWeek.FRIDAY,
        "cumartesi" to DayOfWeek.SATURDAY,
        "pazar" to DayOfWeek.SUNDAY,
    )

    private data class PlaceCue(
        val phrases: List<String>,
        val trigger: ContextTriggerType,
        val placeKey: String,
    )

    private val placeCues = listOf(
        PlaceCue(
            phrases = listOf("eve gelince", "eve varınca", "eve varinca", "evdeyken"),
            trigger = ContextTriggerType.ARRIVE,
            placeKey = SavedPlaceKeys.HOME,
        ),
        PlaceCue(
            phrases = listOf("evden çıkınca", "evden cikinca", "evden ayrılınca", "evden ayrilinca"),
            trigger = ContextTriggerType.EXIT,
            placeKey = SavedPlaceKeys.HOME,
        ),
        PlaceCue(
            phrases = listOf(
                "işe gelince",
                "ise gelince",
                "işyerine gelince",
                "isyerine gelince",
                "ofise gelince",
            ),
            trigger = ContextTriggerType.ARRIVE,
            placeKey = SavedPlaceKeys.WORK,
        ),
        PlaceCue(
            phrases = listOf(
                "işten çıkınca",
                "isten cikinca",
                "işyerinden çıkınca",
                "isyerinden cikinca",
                "ofisten çıkınca",
                "ofisten cikinca",
            ),
            trigger = ContextTriggerType.EXIT,
            placeKey = SavedPlaceKeys.WORK,
        ),
    )

    fun parse(
        raw: String,
        today: LocalDate = LocalDate.now(),
        ignoredKinds: Set<QuickAddCueKind> = emptySet(),
    ): Result {
        var remaining = raw.trim()
        if (remaining.isEmpty()) {
            return Result(title = "")
        }

        var date: LocalDate? = null
        var time: LocalTime? = null
        var relativeHours: Long? = null
        var durationMinutes: Int? = null
        var weekDays: Set<DayOfWeek> = emptySet()
        var isRecurring = false
        var kind: LifeItemKind? = null
        var contextTrigger: ContextTriggerType? = null
        var resolvedPlaceKey: String? = null
        var personMention: String? = null

        if (QuickAddCueKind.PERSON !in ignoredKinds) {
            personMentionRegex.find(remaining)?.let { match ->
                personMention = match.groupValues[1].trim().takeIf { it.isNotEmpty() }
                remaining = remaining.replace(match.value, " ")
            }
        }

        if (QuickAddCueKind.PLACE !in ignoredKinds) {
            val lowerForPlace = remaining.lowercase(tr)
            placeCues.firstOrNull { (phrases) ->
                phrases.any { phrase -> containsPhrase(lowerForPlace, phrase) }
            }?.let { (phrases, trigger, placeKey) ->
                contextTrigger = trigger
                resolvedPlaceKey = placeKey
                kind = LifeItemKind.REMINDER
                phrases.forEach { phrase ->
                    remaining = removePhrase(remaining, phrase)
                }
            }
        }

        if (QuickAddCueKind.KIND !in ignoredKinds) {
            if (notePrefixRegex.containsMatchIn(remaining)) {
                kind = LifeItemKind.NOTE
                remaining = remaining.replaceFirst(notePrefixRegex, "")
            }

            val lower = remaining.lowercase(tr)
            when (kind) {
                null -> when {
                    containsWord(lower, "alışkanlık") || containsWord(lower, "aliskanlik") -> {
                        kind = LifeItemKind.HABIT
                        remaining = removeWord(remaining, "alışkanlık", "aliskanlik")
                    }
                    containsWord(lower, "hatırlat") ||
                        containsWord(lower, "hatirlat") ||
                        containsWord(lower, "hatırlatma") ||
                        containsWord(lower, "hatirlatma") -> {
                        kind = LifeItemKind.REMINDER
                        remaining = removeWord(
                            remaining,
                            "hatırlat",
                            "hatirlat",
                            "hatırlatma",
                            "hatirlatma",
                        )
                    }
                    containsWord(lower, "etkinlik") || containsWord(lower, "randevu") -> {
                        kind = LifeItemKind.EVENT
                        remaining = removeWord(remaining, "etkinlik", "randevu")
                    }
                }
                else -> Unit
            }
        }

        val allowWeekdays = QuickAddCueKind.WEEKDAYS !in ignoredKinds
        val allowDate = QuickAddCueKind.DATE !in ignoredKinds

        if (allowWeekdays) {
            val lowerForRecurring = remaining.lowercase(tr)
            if (containsWord(lowerForRecurring, "her hafta") || containsWord(lowerForRecurring, "her")) {
                isRecurring = true
                remaining = removeWord(remaining, "her hafta", "her")
            }

            val foundDays = linkedSetOf<DayOfWeek>()
            dayNames.entries
                .sortedByDescending { it.key.length }
                .forEach { (name, day) ->
                    if (containsWord(remaining.lowercase(tr), name)) {
                        foundDays += day
                        remaining = removeWord(remaining, name)
                    }
                }

            if (foundDays.isNotEmpty()) {
                weekDays = foundDays
                remaining = removeWord(remaining, "ve", "ile")
                remaining = remaining.replace(Regex("\\s*,\\s*"), " ")
                date = if (foundDays.size == 1 && !isRecurring) {
                    val day = foundDays.first()
                    today.with(TemporalAdjusters.nextOrSame(day)).let { candidate ->
                        if ((candidate == today) && (LocalTime.now().hour >= 20)) {
                            today.with(TemporalAdjusters.next(day))
                        } else if (candidate.isBefore(today)) {
                            today.with(TemporalAdjusters.next(day))
                        } else {
                            candidate
                        }
                    }
                } else {
                    FlexibleRepeatRules.nextOnOrAfter(today, foundDays)
                }
            }
        }

        if (allowDate && weekDays.isEmpty()) {
            val lowerDates = remaining.lowercase(tr)
            when {
                containsWord(lowerDates, "yarın") || containsWord(lowerDates, "yarin") -> {
                    date = today.plusDays(1)
                    remaining = removeWord(remaining, "yarın", "yarin")
                }
                containsWord(lowerDates, "bugün") || containsWord(lowerDates, "bugun") -> {
                    date = today
                    remaining = removeWord(remaining, "bugün", "bugun")
                }
                containsWord(lowerDates, "öbür gün") || containsWord(lowerDates, "obur gun") ||
                    containsWord(lowerDates, "öbürgün") || containsWord(lowerDates, "oburgun") -> {
                    date = today.plusDays(2)
                    remaining = removeWord(
                        remaining,
                        "öbür gün",
                        "obur gun",
                        "öbürgün",
                        "oburgun",
                    )
                }
            }
        }

        if (QuickAddCueKind.RELATIVE_HOURS !in ignoredKinds) {
            relativeHoursRegex.find(remaining)?.let { match ->
                relativeHours = match.groupValues[1].toLongOrNull()?.coerceIn(1, 48)
                remaining = remaining.replace(match.value, " ")
                if (date == null) {
                    date = today
                }
            }
        }

        if (QuickAddCueKind.DURATION !in ignoredKinds) {
            durationMinutesRegex.find(remaining)?.let { match ->
                durationMinutes = match.groupValues[1].toIntOrNull()?.coerceIn(1, 24 * 60)
                remaining = remaining.replace(match.value, " ")
            } ?: durationHoursRegex.find(remaining)?.let { match ->
                val hours = match.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: return@let
                durationMinutes = (hours * 60).coerceIn(1, 24 * 60)
                remaining = remaining.replace(match.value, " ")
            }
        }

        if (QuickAddCueKind.TIME !in ignoredKinds) {
            timeRegex.find(remaining)?.let { match ->
                val hour = match.groupValues[1].toIntOrNull() ?: return@let
                val minute = match.groupValues.getOrNull(2)?.toIntOrNull() ?: 0
                if ((hour in (0..23)) && (minute in (0..59))) {
                    time = LocalTime.of(hour, minute)
                    remaining = remaining.replace(match.value, " ")
                    if (date == null) {
                        date = today
                    }
                }
            }
        }

        val title = remaining
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(' ', ',', '-', ':')

        return Result(
            title = title.ifBlank { raw.trim() },
            date = date,
            time = time,
            relativeHours = relativeHours,
            durationMinutes = durationMinutes,
            weekDays = weekDays,
            isRecurring = isRecurring,
            kind = kind,
            contextTrigger = contextTrigger,
            placeKey = resolvedPlaceKey,
            personMention = personMention,
        )
    }

    private fun containsPhrase(haystack: String, phrase: String): Boolean {
        val pattern = Regex(
            pattern = "(^|\\s)${Regex.escape(phrase)}($|\\s)",
            option = RegexOption.IGNORE_CASE,
        )
        return pattern.containsMatchIn(haystack)
    }

    private fun containsWord(haystack: String, needle: String): Boolean {
        val pattern = Regex(
            pattern = "(^|\\s)${Regex.escape(needle)}($|\\s)",
            option = RegexOption.IGNORE_CASE,
        )
        return pattern.containsMatchIn(haystack)
    }

    private fun removePhrase(source: String, phrase: String): String =
        source.replace(
            Regex("(?i)(^|\\s)${Regex.escape(phrase)}(?=\\s|$)"),
            " ",
        )

    private fun removeWord(source: String, vararg words: String): String {
        var result = source
        words.forEach { word ->
            result = result.replace(
                Regex("(?i)(^|\\s)${Regex.escape(word)}(?=\\s|$)"),
                " ",
            )
        }
        return result
    }
}
