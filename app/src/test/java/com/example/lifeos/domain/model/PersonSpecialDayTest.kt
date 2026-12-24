package com.example.lifeos.domain.model

import java.time.LocalDate
import java.time.MonthDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersonSpecialDayTest {
    @Test
    fun yearlessBirthdayAppearsAtYearBoundaryWithoutAge() {
        val day = PersonSpecialDay(PersonSpecialDayKind.BIRTHDAY, MonthDay.of(1, 2))
        val next = day.nextOnOrAfter(LocalDate.of(2026, 12, 31))
        assertEquals(LocalDate.of(2027, 1, 2), next)
        assertNull(day.yearsElapsed(next))
    }

    @Test
    fun leapDayUsesLastDayOfFebruaryAndKeepsKnownAge() {
        val day = PersonSpecialDay(PersonSpecialDayKind.BIRTHDAY, MonthDay.of(2, 29), 2000)
        assertEquals(LocalDate.of(2027, 2, 28), day.dateIn(2027))
        assertEquals(27, day.yearsElapsed(LocalDate.of(2027, 2, 28)))
        assertEquals(LocalDate.of(2028, 2, 29), day.dateIn(2028))
        assertNull(day.dateIn(1999))
    }

    @Test(expected = IllegalArgumentException::class)
    fun explicitNonLeapOriginIsRejected() {
        PersonSpecialDay(PersonSpecialDayKind.BIRTHDAY, MonthDay.of(2, 29), 2001)
    }
}
