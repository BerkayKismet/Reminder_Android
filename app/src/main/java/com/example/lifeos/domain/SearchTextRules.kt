package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import java.util.Locale

/**
 * T9 yazım toleransı: Türkçe aksan/ı-i katlama ve eşleşme kalitesi.
 * "cagri" sorgusu "Çağrı"yı bulur; tam (aksansız katlamaya gerek duymayan) eşleşmeler önce gelir.
 */
object SearchTextRules {
    private val tr = Locale.forLanguageTag("tr")

    enum class MatchQuality {
        /** Alan, sorguyla Türkçe büyük/küçük harf duyarsız eşit. */
        EXACT_EQUALS,
        /** Alan, sorguyu aksan katlamadan içerir. */
        EXACT_CONTAINS,
        /** Yalnızca katlanmış metinde eşleşme. */
        FOLDED_CONTAINS,
        NONE,
    }

    fun fold(raw: String): String {
        val lower = raw.lowercase(tr)
        val out = StringBuilder(lower.length)
        for (ch in lower) {
            out.append(
                when (ch) {
                    'ç' -> 'c'
                    'ğ' -> 'g'
                    'ı' -> 'i'
                    'ö' -> 'o'
                    'ş' -> 's'
                    'ü' -> 'u'
                    'â' -> 'a'
                    'ê' -> 'e'
                    'î' -> 'i'
                    'ô' -> 'o'
                    'û' -> 'u'
                    else -> ch
                },
            )
        }
        return out.toString()
    }

    fun contains(haystack: String, needle: String): Boolean {
        val n = needle.trim()
        if (n.isEmpty()) return false
        val hayLower = haystack.lowercase(tr)
        val needleLower = n.lowercase(tr)
        if (hayLower.contains(needleLower)) return true
        return fold(hayLower).contains(fold(needleLower))
    }

    fun quality(haystack: String, needle: String): MatchQuality {
        val n = needle.trim()
        if (n.isEmpty() || haystack.isEmpty()) return MatchQuality.NONE
        val hayLower = haystack.lowercase(tr)
        val needleLower = n.lowercase(tr)
        if (hayLower == needleLower) return MatchQuality.EXACT_EQUALS
        if (hayLower.contains(needleLower)) return MatchQuality.EXACT_CONTAINS
        if (fold(hayLower).contains(fold(needleLower))) return MatchQuality.FOLDED_CONTAINS
        return MatchQuality.NONE
    }

    fun bestQuality(fields: Iterable<String?>, needle: String): MatchQuality {
        var best = MatchQuality.NONE
        for (field in fields) {
            if (field.isNullOrEmpty()) continue
            val q = quality(field, needle)
            if (q.ordinal < best.ordinal) best = q
            if (best == MatchQuality.EXACT_EQUALS) return best
        }
        return best
    }

    fun matchesTask(task: Task, needle: String): Boolean =
        taskMatchQuality(task, needle) != MatchQuality.NONE

    fun taskMatchQuality(task: Task, needle: String): MatchQuality {
        val fields = buildList {
            add(task.title)
            add(task.description)
            task.subtasks.forEach { add(it.title) }
            task.tags.forEach { add(it) }
        }
        return bestQuality(fields, needle)
    }

    fun hitMatchQuality(title: String, subtitle: String?, needle: String): MatchQuality =
        bestQuality(listOf(title, subtitle), needle)
}
