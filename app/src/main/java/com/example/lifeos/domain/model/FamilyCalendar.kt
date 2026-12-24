package com.example.lifeos.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class FamilyCalendarDay(val date: LocalDate, val zone: ZoneId)

data class BusyMinutes(val start: Int, val end: Int) {
    init {
        require(start in 0 until 1440 && end in (start + 1)..1440)
    }
}

data class FamilyCalendarResponse(
    val sharingId: String,
    val day: FamilyCalendarDay,
    val member: String,
    val updatedAt: Instant,
    val busy: List<BusyMinutes>,
) {
    init {
        require(isSharedListUuid(sharingId))
        require(member == member.trim() && member.length in 1..80 && member.none(Char::isISOControl))
        require(busy.size <= 1440)
    }
}

object FamilyCalendar {
    fun members(input: String): List<String> =
        input.lineSequence().map(String::trim).filter(String::isNotEmpty)
            .distinctBy(::memberKey).toList()

    fun memberKey(name: String): String = name.trim().lowercase()

    fun latest(
        responses: List<FamilyCalendarResponse>,
        incoming: FamilyCalendarResponse,
    ): List<FamilyCalendarResponse> {
        val key = memberKey(incoming.member)
        val previous = responses.firstOrNull { memberKey(it.member) == key }
        if (previous != null && previous.updatedAt >= incoming.updatedAt) return responses
        return responses.filterNot { memberKey(it.member) == key } + incoming
    }

    /** null means a required participant has not replied. */
    fun commonFree(
        expected: List<String>,
        responses: List<FamilyCalendarResponse>,
    ): List<BusyMinutes>? {
        val byMember = responses.associateBy { memberKey(it.member) }
        if (expected.size < 2 || expected.any { memberKey(it) !in byMember }) return null
        val busy = expected.flatMap { byMember.getValue(memberKey(it)).busy }.sortedBy { it.start }
        return buildList {
            var cursor = 0
            for (interval in busy) {
                if (cursor < interval.start) add(BusyMinutes(cursor, interval.start))
                cursor = maxOf(cursor, interval.end)
            }
            if (cursor < 1440) add(BusyMinutes(cursor, 1440))
        }
    }
}
