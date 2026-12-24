package com.example.lifeos.domain

import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.FamilyCalendar
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.model.FamilyCalendarResponse
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.GetFamilyBusyTimesUseCase
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FamilyCalendarTest {
    private val day = FamilyCalendarDay(LocalDate.of(2026, 12, 24), ZoneId.of("Europe/Istanbul"))

    @Test
    fun missingParticipantBlocksResultWhileExplicitEmptyReplyCounts() {
        val expected = FamilyCalendar.members("Ada\nDeniz\n ada ")
        val ada = response("ADA", 1, BusyMinutes(540, 600))
        assertNull(FamilyCalendar.commonFree(expected, listOf(ada, response("Ece", 2))))
        assertEquals(
            listOf(BusyMinutes(0, 540), BusyMinutes(600, 1440)),
            FamilyCalendar.commonFree(expected, listOf(ada, response("Deniz", 2))),
        )
    }

    @Test
    fun newestReplyReplacesOlderIntervalsAndReplayKeepsNewest() {
        val old = response("Ada", 1, BusyMinutes(540, 600))
        val new = response("ada", 4, BusyMinutes(600, 700))
        val deniz = response("Deniz", 2, BusyMinutes(650, 800), BusyMinutes(800, 900))
        val latest = FamilyCalendar.latest(listOf(old, deniz), new)
        assertEquals(latest, FamilyCalendar.latest(latest, old))
        assertEquals(
            listOf(BusyMinutes(0, 600), BusyMinutes(900, 1440)),
            FamilyCalendar.commonFree(listOf("Ada", "Deniz"), latest),
        )
    }

    @Test
    fun fullDayBusyLeavesNoCommonTime() {
        val ada = response("Ada", 1, BusyMinutes(0, 1440))
        assertEquals(emptyList<BusyMinutes>(), FamilyCalendar.commonFree(
            listOf("Ada", "Deniz"), listOf(ada, response("Deniz", 2)),
        ))
    }

    @Test
    fun candidatesClipOvernightEventsAndExcludeCompletedAndUndatedItems() = runBlocking {
        val previous = Task(
            id = 1,
            title = "Private title",
            description = "Private notes",
            placeLabel = "Private location",
            isPrivate = true,
            categoryId = 1,
            kind = LifeItemKind.EVENT,
            date = day.date.minusDays(1),
            planTime = LocalTime.of(23, 45),
            estimatedMinutes = 45,
        )
        val tasks = FakeTaskRepository().apply {
            this.tasks += previous
            this.tasks += previous.copy(id = 2, date = day.date, planTime = LocalTime.NOON, isCompleted = true)
            this.tasks += previous.copy(id = 3, date = null)
        }
        assertEquals(listOf(BusyMinutes(0, 30)), GetFamilyBusyTimesUseCase(tasks)(day))
    }

    private fun response(member: String, time: Long, vararg busy: BusyMinutes) = FamilyCalendarResponse(
        "be58f124-45eb-47c5-8aa2-0251321c04ae", day, member, Instant.ofEpochSecond(time), busy.toList(),
    )
}
