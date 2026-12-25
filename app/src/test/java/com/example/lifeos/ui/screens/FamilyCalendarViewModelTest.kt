package com.example.lifeos.ui.screens

import com.example.lifeos.R
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.model.FamilyCalendarResponse
import com.example.lifeos.domain.repository.FamilyCalendarRepository
import com.example.lifeos.domain.usecase.GetFamilyBusyTimesUseCase
import com.example.lifeos.ui.MainDispatcherRule
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class FamilyCalendarViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val calendar = Calendar()
    private val viewModel = FamilyCalendarViewModel(calendar, GetFamilyBusyTimesUseCase(FakeTaskRepository()))
    private val day = FamilyCalendarDay(LocalDate.of(2026, 5, 2), ZoneId.of("UTC"))

    @Test
    fun preparedExportIsSentOnceAndCancelledPickerSendsNothing() {
        viewModel.prepare(1, "s", day, "Ayşe", emptyList())
        viewModel.save(null)
        viewModel.save("content://late")
        assertEquals(0, calendar.sent)

        viewModel.prepare(1, "s", day, "Ayşe", emptyList())
        viewModel.save("content://out")
        viewModel.save("content://again")

        assertEquals(1, calendar.sent)
        assertEquals(R.string.family_calendar_saved, viewModel.state.value.message)
    }

    @Test
    fun failedOpenReportsErrorAndCanBeRetried() {
        calendar.fail = true
        viewModel.open(1, day, "content://in")
        assertEquals(R.string.family_calendar_open_failed, viewModel.state.value.message)
        assertFalse(viewModel.state.value.busy)

        calendar.fail = false
        viewModel.open(1, day, "content://in")
        assertEquals(R.string.family_calendar_received, viewModel.state.value.message)
    }

    private class Calendar : FamilyCalendarRepository {
        var fail = false
        var sent = 0

        override suspend fun responses(listId: Long, day: FamilyCalendarDay) =
            emptyList<FamilyCalendarResponse>()

        override suspend fun receive(listId: Long, day: FamilyCalendarDay, uri: String): Boolean {
            if (fail) throw IOException("bozuk")
            return true
        }

        override suspend fun send(
            listId: Long,
            sharingId: String,
            day: FamilyCalendarDay,
            member: String,
            busy: List<BusyMinutes>,
            uri: String,
        ) {
            sent++
        }
    }
}
