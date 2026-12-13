package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.MedicationDoseStatus
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class MedicationDoseCalculatorTest {

    @Test
    fun nonMedicationIsNone() {
        val habit = baseHabit(isMedication = false)
        assertEquals(
            MedicationDoseStatus.NONE,
            MedicationDoseCalculator.status(habit, completionCount = 0, now = LocalTime.of(10, 0)),
        )
    }

    @Test
    fun takenWhenTargetMet() {
        val habit = baseHabit(isMedication = true)
        assertEquals(
            MedicationDoseStatus.TAKEN,
            MedicationDoseCalculator.status(habit, completionCount = 1, now = LocalTime.of(20, 0)),
        )
    }

    @Test
    fun dueInsideWindow() {
        val habit = baseHabit(isMedication = true, due = LocalTime.of(9, 0), window = 60)
        assertEquals(
            MedicationDoseStatus.DUE,
            MedicationDoseCalculator.status(habit, completionCount = 0, now = LocalTime.of(9, 10)),
        )
    }

    @Test
    fun upcomingBeforeWindow() {
        val habit = baseHabit(isMedication = true, due = LocalTime.of(12, 0), window = 60)
        assertEquals(
            MedicationDoseStatus.UPCOMING,
            MedicationDoseCalculator.status(habit, completionCount = 0, now = LocalTime.of(10, 0)),
        )
    }

    @Test
    fun missedAfterWindow() {
        val habit = baseHabit(isMedication = true, due = LocalTime.of(8, 0), window = 60)
        assertEquals(
            MedicationDoseStatus.MISSED,
            MedicationDoseCalculator.status(habit, completionCount = 0, now = LocalTime.of(10, 0)),
        )
    }

    @Test
    fun dueAcrossMidnightWrap() {
        val habit = baseHabit(isMedication = true, due = LocalTime.of(0, 10), window = 60)
        assertEquals(
            MedicationDoseStatus.DUE,
            MedicationDoseCalculator.status(habit, completionCount = 0, now = LocalTime.of(23, 50)),
        )
    }

    @Test
    fun upcomingBeforeMidnightWindow() {
        val habit = baseHabit(isMedication = true, due = LocalTime.of(0, 10), window = 60)
        assertEquals(
            MedicationDoseStatus.UPCOMING,
            MedicationDoseCalculator.status(habit, completionCount = 0, now = LocalTime.of(23, 0)),
        )
    }

    private fun baseHabit(
        isMedication: Boolean,
        due: LocalTime = LocalTime.of(9, 0),
        window: Int? = 60,
    ): Task = Task(
        title = "İlaç",
        date = LocalDate.of(2026, 3, 10),
        categoryId = 1L,
        kind = LifeItemKind.HABIT,
        notificationTime = due,
        isMedication = isMedication,
        doseWindowMinutes = window,
        habitTargetPerDay = 1,
    )
}
