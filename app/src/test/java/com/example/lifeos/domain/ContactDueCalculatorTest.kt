package com.example.lifeos.domain

import com.example.lifeos.domain.model.Person
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ContactDueCalculatorTest {

    private val today = LocalDate.of(2026, 3, 10)

    @Test
    fun dueWhenNeverContactedAndIntervalSet() {
        val person = Person(
            displayName = "Anne",
            preferredContactEveryDays = 7,
        )
        assertTrue(ContactDueCalculator.isDue(person, today))
    }

    @Test
    fun notDueInsideInterval() {
        val person = Person(
            displayName = "Anne",
            preferredContactEveryDays = 7,
            lastContactAt = today.minusDays(3),
        )
        assertFalse(ContactDueCalculator.isDue(person, today))
    }

    @Test
    fun dueWhenIntervalElapsed() {
        val person = Person(
            displayName = "Anne",
            preferredContactEveryDays = 7,
            lastContactAt = today.minusDays(7),
        )
        assertTrue(ContactDueCalculator.isDue(person, today))
    }

    @Test
    fun filterSkipsArchivedAndMissingInterval() {
        val due = ContactDueCalculator.filterDue(
            listOf(
                Person(id = 1, displayName = "A", preferredContactEveryDays = 3),
                Person(id = 2, displayName = "B", preferredContactEveryDays = null),
                Person(
                    id = 3,
                    displayName = "C",
                    preferredContactEveryDays = 3,
                    isArchived = true,
                ),
            ),
            today,
        )
        assertEquals(listOf(1L), due.map { it.id })
    }
}
