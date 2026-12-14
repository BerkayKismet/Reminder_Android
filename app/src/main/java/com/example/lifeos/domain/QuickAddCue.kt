package com.example.lifeos.domain

/**
 * Hızlı eklemede metinden çıkarılan yapısal ipucu (T4).
 * Chip’e dokununca yok sayılan türlerle ifade başlıkta kalır.
 */
enum class QuickAddCueKind {
    WEEKDAYS,
    DATE,
    TIME,
    DURATION,
    RELATIVE_HOURS,
    KIND,
    PLACE,
    PERSON,
    /** Anlaşılan başlık; geri alınmaz. */
    TITLE,
}

data class QuickAddCueChip(
    val kind: QuickAddCueKind,
    val label: String,
    /** Tek dokunuşla geri alınabilir yapısal ipuçları. */
    val dismissible: Boolean = true,
)

fun parseIgnoredCueKinds(names: Set<String>): Set<QuickAddCueKind> =
    names.mapNotNull { name ->
        runCatching { QuickAddCueKind.valueOf(name) }.getOrNull()
    }.toSet()
