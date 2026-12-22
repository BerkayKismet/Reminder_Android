package com.example.lifeos

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.PersonalRoutineJson
import com.example.lifeos.data.repository.DefaultPersonalRoutineRepository
import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.PersonalRoutineStep
import com.example.lifeos.domain.model.RoutineStepOutcome
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonalRoutinePersistenceTest {
    @Test
    fun storesProgressRejectsRepeatedCommandsAndRestoresSnapshot() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            val repository = DefaultPersonalRoutineRepository(database)
            val date = LocalDate.of(2026, 12, 22)
            val routine = PersonalRoutine(
                name = "Sabah",
                steps = listOf(PersonalRoutineStep("Esne", 6), PersonalRoutineStep("Su iç", 2)),
            )
            val id = repository.create(routine)
            val original = routine.copy(id = id)
            assertEquals(original, repository.getAll().single())
            assertTrue(repository.advance(original, date, RoutineStepOutcome.SKIPPED))
            assertFalse(repository.advance(original, date, RoutineStepOutcome.COMPLETED))

            val reopened = DefaultPersonalRoutineRepository(database).getAll().single()
            assertEquals(listOf(RoutineStepOutcome.SKIPPED), reopened.outcomesOn(date))
            assertEquals(routine.steps, reopened.steps)

            val json = PersonalRoutineJson.encodeAll(listOf(reopened)).toString()
            repository.replaceAll(PersonalRoutineJson.decodeAll(null))
            assertTrue(repository.getAll().isEmpty())
            repository.replaceAll(PersonalRoutineJson.decodeAll(JSONArray(json)))
            assertEquals(reopened, repository.getAll().single())
            assertTrue(repository.advance(reopened, date, RoutineStepOutcome.COMPLETED))
            val finished = repository.getAll().single()
            assertEquals(
                listOf(RoutineStepOutcome.SKIPPED, RoutineStepOutcome.COMPLETED),
                finished.outcomesOn(date),
            )
            assertTrue(finished.outcomesOn(date.plusDays(1)).isEmpty())
        } finally {
            database.close()
        }
    }
}
