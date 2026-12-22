package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.RoutineStepOutcome
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface PersonalRoutineRepository {
    fun observeAll(): Flow<List<PersonalRoutine>>
    suspend fun create(routine: PersonalRoutine): Long
    suspend fun advance(expected: PersonalRoutine, date: LocalDate, outcome: RoutineStepOutcome): Boolean
    suspend fun getAll(): List<PersonalRoutine>
    suspend fun replaceAll(routines: List<PersonalRoutine>)
}
