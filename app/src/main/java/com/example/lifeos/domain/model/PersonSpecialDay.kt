package com.example.lifeos.domain.model

import java.math.BigDecimal
import java.time.LocalDate
import java.time.MonthDay

enum class PersonSpecialDayKind { BIRTHDAY, ANNIVERSARY, OTHER }

data class PersonSpecialDay(
    val kind: PersonSpecialDayKind,
    val monthDay: MonthDay,
    val year: Int? = null,
    val label: String? = null,
) {
    init {
        require(year == null || year in 1..9999 && monthDay.isValidYear(year))
        require(kind != PersonSpecialDayKind.OTHER || !label.isNullOrBlank())
    }

    fun dateIn(calendarYear: Int): LocalDate? =
        monthDay.atYear(calendarYear).takeIf { year == null || calendarYear >= year }

    fun nextOnOrAfter(today: LocalDate): LocalDate {
        val firstYear = maxOf(today.year, year ?: today.year)
        val date = monthDay.atYear(firstYear)
        return if (date >= today) date else monthDay.atYear(firstYear + 1)
    }

    fun yearsElapsed(date: LocalDate): Int? =
        year?.takeIf { dateIn(date.year) == date }?.let { date.year - it }
}

data class PrivateGiftIdea(
    val title: String,
    val budget: BigDecimal? = null,
    val purchased: Boolean = false,
) {
    init {
        require(title.isNotBlank())
        require(budget == null || budget.signum() >= 0 && budget.scale() in 0..2)
    }
}

fun Person.annualSpecialDays(): List<PersonSpecialDay> {
    val legacy = birthday?.let {
        PersonSpecialDay(PersonSpecialDayKind.BIRTHDAY, MonthDay.from(it), it.year)
    }
    return (specialDays + listOfNotNull(legacy)).distinctBy {
        Triple(it.kind, it.monthDay, it.label)
    }
}
