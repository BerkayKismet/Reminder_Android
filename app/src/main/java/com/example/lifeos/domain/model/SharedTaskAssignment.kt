package com.example.lifeos.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class SharedTaskAssignment(
    val members: List<String>,
    val startWeek: LocalDate? = null,
    val handoff: WeeklyHandoff? = null,
) {
    init {
        require(members.size in 1..MAX_MEMBERS && members.all(::isValidMember))
        require(members.distinctBy { it.lowercase() }.size == members.size)
        require(if (startWeek == null) members.size == 1 else members.size >= 2)
        require(startWeek == null || startWeek.dayOfWeek == DayOfWeek.MONDAY)
        require(handoff == null || (
            startWeek != null && handoff.week.dayOfWeek == DayOfWeek.MONDAY &&
                handoff.week >= startWeek && handoff.member in members
            ))
    }

    fun assigneeOn(date: LocalDate): String {
        val start = startWeek ?: return members.single()
        val week = weekOf(date)
        if (handoff?.week == week) return handoff.member
        val elapsed = ChronoUnit.WEEKS.between(start, week).coerceAtLeast(0)
        return members[(elapsed % members.size).toInt()]
    }

    data class WeeklyHandoff(val week: LocalDate, val member: String)

    companion object {
        const val MAX_MEMBERS = 20

        fun isValidMember(name: String): Boolean =
            name.isNotBlank() && name == name.trim() &&
                name.length <= 80 && name.none { it.isISOControl() }

        fun weekOf(date: LocalDate): LocalDate =
            date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
}
