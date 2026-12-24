package com.example.lifeos.domain

import com.example.lifeos.domain.model.Person
import java.time.LocalDate

/**
 * "Son iletişim" panosu: tercih edilen aralık aşılmış aktif kişiler.
 */
object ContactDueCalculator {
    fun isDue(person: Person, today: LocalDate = LocalDate.now()): Boolean {
        if (person.isArchived) return false
        val everyDays = person.preferredContactEveryDays ?: return false
        if (everyDays <= 0) return false
        val last = person.latestContactDate ?: return true
        return !last.plusDays(everyDays.toLong()).isAfter(today)
    }

    fun filterDue(
        people: List<Person>,
        today: LocalDate = LocalDate.now(),
    ): List<Person> = people
        .filter { isDue(it, today) }
        .sortedWith(
            compareBy<Person> { it.latestContactDate ?: LocalDate.MIN }
                .thenBy { it.displayName.lowercase() },
        )
}
