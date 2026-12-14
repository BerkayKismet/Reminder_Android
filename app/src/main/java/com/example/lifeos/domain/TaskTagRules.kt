package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import java.text.Collator
import java.util.Locale

/**
 * T6 çoklu etiketler: serbest metin etiketleri, AND süzme ve birleştirme.
 * Birleştirme kaydı çoğaltmaz; aynı kayıtta çakışan etiketler tekilleşir.
 */
object TaskTagRules {
    const val MAX_TAGS_PER_TASK = 8
    const val MAX_TAG_LENGTH = 40

    private val tr = Locale.forLanguageTag("tr")
    private val whitespace = Regex("\\s+")

    fun normalizeDisplay(raw: String): String? {
        val trimmed = raw.trim().replace(whitespace, " ")
        if (trimmed.isEmpty()) return null
        return trimmed.take(MAX_TAG_LENGTH)
    }

    fun identityKey(tag: String): String =
        normalizeDisplay(tag)?.lowercase(tr).orEmpty()

    fun normalizeList(tags: List<String>): List<String> {
        val seen = linkedSetOf<String>()
        val result = ArrayList<String>(tags.size.coerceAtMost(MAX_TAGS_PER_TASK))
        for (raw in tags) {
            if (result.size >= MAX_TAGS_PER_TASK) break
            val display = normalizeDisplay(raw) ?: continue
            val key = identityKey(display)
            if (key.isEmpty() || key in seen) continue
            seen += key
            result += display
        }
        return result
    }

    fun add(tags: List<String>, raw: String): List<String> =
        normalizeList(tags + listOfNotNull(normalizeDisplay(raw)))

    fun remove(tags: List<String>, raw: String): List<String> {
        val key = identityKey(raw)
        if (key.isEmpty()) return normalizeList(tags)
        return normalizeList(tags.filterNot { identityKey(it) == key })
    }

    /** Seçilen etiketlerin hepsine sahip kayıtlar (AND). */
    fun matchesAll(taskTags: List<String>, required: Collection<String>): Boolean {
        if (required.isEmpty()) return true
        val keys = taskTags.mapTo(HashSet()) { identityKey(it) }
        return required.all { identityKey(it) in keys }
    }

    fun mergeInList(tags: List<String>, from: String, into: String): List<String> {
        val fromKey = identityKey(from)
        val intoDisplay = normalizeDisplay(into) ?: return normalizeList(tags)
        if (fromKey.isEmpty() || fromKey == identityKey(intoDisplay)) {
            return normalizeList(tags)
        }
        return normalizeList(
            tags.map { tag ->
                if (identityKey(tag) == fromKey) intoDisplay else tag
            },
        )
    }

    /** Tüm görevlerde kullanılan etiket kataloğu (görünen ad, A→Z). */
    fun catalog(tasks: Iterable<Task>): List<String> {
        val byKey = linkedMapOf<String, String>()
        for (task in tasks) {
            for (tag in task.tags) {
                val key = identityKey(tag)
                if (key.isEmpty()) continue
                val display = normalizeDisplay(tag) ?: continue
                byKey.putIfAbsent(key, display)
            }
        }
        val collator = Collator.getInstance(tr)
        return byKey.values.sortedWith { a, b -> collator.compare(a, b) }
    }

    data class MergeResult(
        val updatedTasks: List<Task>,
        val affectedCount: Int,
        val from: String,
        val into: String,
    )

    /**
     * [from] etiketini [into] ile değiştirir. Aynı kayıtta ikisi de varsa tek [into] kalır;
     * görev sayısı artmaz.
     */
    fun mergeAcrossTasks(
        tasks: List<Task>,
        from: String,
        into: String,
    ): MergeResult? {
        val fromKey = identityKey(from)
        val intoDisplay = normalizeDisplay(into) ?: return null
        if (fromKey.isEmpty() || fromKey == identityKey(intoDisplay)) return null

        val updated = ArrayList<Task>()
        for (task in tasks) {
            if (task.tags.none { identityKey(it) == fromKey }) continue
            val nextTags = mergeInList(task.tags, from = from, into = intoDisplay)
            if (nextTags == task.tags) continue
            updated += task.copy(tags = nextTags)
        }
        if (updated.isEmpty()) return null
        return MergeResult(
            updatedTasks = updated,
            affectedCount = updated.size,
            from = normalizeDisplay(from) ?: from,
            into = intoDisplay,
        )
    }
}
