package com.example.lifeos.domain

import com.example.lifeos.domain.model.Person
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersonMentionMatcherTest {

    private val people = listOf(
        Person(id = 1, displayName = "Anne"),
        Person(id = 2, displayName = "Berkay", relationLabel = "kardeş"),
        Person(id = 3, displayName = "Eski", isArchived = true),
    )

    @Test
    fun matchesDisplayNameIgnoreCase() {
        assertEquals(1L, PersonMentionMatcher.resolve("anne", people)?.id)
    }

    @Test
    fun matchesRelationLabel() {
        assertEquals(2L, PersonMentionMatcher.resolve("kardeş", people)?.id)
    }

    @Test
    fun ignoresArchived() {
        assertNull(PersonMentionMatcher.resolve("Eski", people))
    }
}
