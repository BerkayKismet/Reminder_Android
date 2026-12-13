package com.example.lifeos.domain

import com.example.lifeos.domain.model.Person
import java.util.Locale

/** `@etiket` → aktif kişi kartı eşlemesi (tam ad, önek veya ilişki etiketi). */
object PersonMentionMatcher {
    private val tr = Locale.forLanguageTag("tr")

    fun resolve(mention: String?, people: Collection<Person>): Person? {
        val key = mention?.trim()?.lowercase(tr).orEmpty()
        if (key.isEmpty()) return null
        val active = people.filterNot { it.isArchived }
        return active.firstOrNull { it.displayName.equals(mention, ignoreCase = true) }
            ?: active.firstOrNull { it.displayName.lowercase(tr).startsWith(key) }
            ?: active.firstOrNull {
                it.relationLabel?.equals(mention, ignoreCase = true) == true
            }
            ?: active.firstOrNull {
                it.relationLabel?.lowercase(tr)?.startsWith(key) == true
            }
    }
}
