package com.example.lifeos.ui.routine

import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.PersonalRoutineStep
import com.example.lifeos.domain.model.RoutineStepOutcome
import com.example.lifeos.domain.repository.PersonalRoutineRepository
import com.example.lifeos.ui.MainDispatcherRule
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PersonalRoutineViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = Routines()
    // ViewModel kurulurken Main dispatcher gerekir; kural kurulduktan sonra oluşturulmalı.
    private val viewModel by lazy { PersonalRoutineViewModel(repository) }
    private val routine = PersonalRoutine("Sabah", listOf(PersonalRoutineStep("Su", 1)), id = 1)

    @Test
    fun failedCreateKeepsErrorUntilClearedOrRetried() {
        var saved = 0
        repository.fail = true
        viewModel.create(routine) { saved++ }
        assertEquals(RoutineWriteState(failed = true), viewModel.write.value)
        assertEquals(0, saved)

        viewModel.clearError()
        assertEquals(RoutineWriteState(), viewModel.write.value)

        repository.fail = false
        viewModel.create(routine) { saved++ }
        assertEquals(1, saved)
    }

    @Test
    fun advancingAStaleDayIsRejectedWithoutWriting() {
        viewModel.advance(routine, LocalDate.of(2000, 1, 1), RoutineStepOutcome.entries.first())

        assertEquals(RoutineWriteState(failed = true), viewModel.write.value)
        assertEquals(0, repository.advanced)
    }

    private class Routines : PersonalRoutineRepository {
        var fail = false
        var advanced = 0

        override suspend fun create(routine: PersonalRoutine): Long {
            if (fail) throw IOException("disk")
            return 1
        }

        override suspend fun advance(
            expected: PersonalRoutine,
            date: LocalDate,
            outcome: RoutineStepOutcome,
        ): Boolean {
            advanced++
            return true
        }

        override fun observeAll(): Flow<List<PersonalRoutine>> = flowOf(emptyList())
        override suspend fun getAll(): List<PersonalRoutine> = emptyList()
        override suspend fun replaceAll(routines: List<PersonalRoutine>) = Unit
    }
}
