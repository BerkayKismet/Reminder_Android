package com.example.lifeos.domain

import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SearchQuestionRulesTest {
    private val today = LocalDate.of(2026, 12, 22)
    private val people = listOf(Person(id = 1, displayName = "Çağrı"), Person(id = 2, displayName = "İpek"))

    @Test
    fun parsesWaitingQuestionAsMondayToSunday() {
        assertEquals(
            SearchQuestion.Waiting(today.minusDays(1), today.plusDays(5)),
            SearchQuestionRules.parse("Bu hafta kimden yanıt bekliyorum?", today),
        )
    }

    @Test
    fun parsesAvailabilityQuestionWithTurkishOrFoldedSpelling() {
        val expected = SearchQuestion.Availability(today.plusDays(1), 45)
        assertEquals(expected, SearchQuestionRules.parse("Yarın 45 dakikalık boşluğum ne zaman?", today))
        assertEquals(expected, SearchQuestionRules.parse(" YARIN  45 DK BOSLUK NE ZAMAN ? ", today))
    }

    @Test
    fun unsupportedAndInvalidQuestionsStayInNormalSearch() {
        listOf(
            "Çağrı",
            "Sunumu yarın 14.00'e taşı",
            "Yarın 0 dakikalık boşluğum ne zaman?",
            "Yarın 1441 dakikalık boşluğum ne zaman?",
            "Yarın 999999999999 dakikalık boşluğum ne zaman?",
            "Yarın 45 dakikalık boşluğum ne zaman? Toplantı ekle",
        ).forEach { assertNull(it, SearchQuestionRules.parse(it, today)) }
    }

    @Test
    fun waitingResultsIncludeBothDateBoundariesAndExcludeInactiveOrUnlinkedRecords() {
        val from = today.minusDays(1)
        val through = today.plusDays(5)
        val first = waiting(1, from)
        val last = waiting(2, through, personId = 2)
        val records = listOf(
            last,
            first.copy(id = 3, date = from.minusDays(1)),
            last.copy(id = 4, date = through.plusDays(1)),
            first.copy(id = 5, date = null),
            first.copy(id = 6, isCompleted = true),
            first.copy(id = 7, isArchived = true),
            first.copy(id = 8, gtdStatus = GtdStatus.NEXT),
            first.copy(id = 9, personId = null),
            first,
        )
        assertEquals(
            listOf(WaitingSearchResult(first, people[0]), WaitingSearchResult(last, people[1])),
            SearchQuestionRules.waitingResults(SearchQuestion.Waiting(from, through), records, people),
        )
    }

    @Test
    fun correctingPersonAndDateRecalculatesWaitingResults() {
        val first = waiting(1, today)
        val other = waiting(2, today, personId = 2)
        val tomorrow = waiting(3, today.plusDays(1))
        val tasks = listOf(first, other, tomorrow)
        val question = SearchQuestion.Waiting(today, today, "cagri")
        assertEquals(listOf(first), SearchQuestionRules.waitingResults(question, tasks, people).map { it.task })
        val invalid = question.copy(from = today.plusDays(1))
        assertTrue(SearchQuestionRules.waitingResults(invalid, tasks, people).isEmpty())
        assertEquals(
            listOf(tomorrow),
            SearchQuestionRules.waitingResults(invalid.copy(through = today.plusDays(1)), tasks, people)
                .map { it.task },
        )
    }

    @Test
    fun correctingAvailabilityDayAndDurationUsesPlanIntervals() {
        val question = SearchQuestionRules.parse("Yarın 45 dakikalık boşluğum ne zaman?", today)
            as SearchQuestion.Availability
        val event = waiting(1, question.date).copy(kind = LifeItemKind.EVENT, allDayEventDays = 1)
        fun intervals(filters: SearchQuestion.Availability): List<PlanInterval> =
            PlanAvailabilityFinder.forDay(listOf(event), filters.date, filters.minutes, 0, 0).availableIntervals

        assertTrue(intervals(question).isEmpty())
        assertEquals(
            listOf(PlanInterval(today.atStartOfDay(), today.plusDays(1).atStartOfDay())),
            intervals(question.copy(date = today, minutes = 60)),
        )
    }

    private fun waiting(id: Long, date: LocalDate, personId: Long = 1): Task = Task(
        id = id,
        title = "Takip $id",
        categoryId = 1,
        date = date,
        gtdStatus = GtdStatus.WAITING,
        personId = personId,
    )
}
