package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.PersonalRoutineEntity
import com.example.lifeos.data.mapper.PersonalRoutineJson
import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.RoutineStepOutcome
import com.example.lifeos.domain.repository.PersonalRoutineRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.map
import org.json.JSONObject

class DefaultPersonalRoutineRepository @Inject constructor(
    private val database: TaskDatabase,
) : PersonalRoutineRepository {
    private val dao = database.personalRoutineDao()

    override fun observeAll() = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(routine: PersonalRoutine): Long {
        require(routine.id == 0L)
        return dao.insert(routine.toEntity())
    }

    override suspend fun advance(
        expected: PersonalRoutine,
        date: LocalDate,
        outcome: RoutineStepOutcome,
    ): Boolean = database.withTransaction {
        val current = dao.get(expected.id)?.toDomain()
        if (current != expected) return@withTransaction false
        val updated = current.advance(date, outcome) ?: return@withTransaction false
        dao.update(updated.toEntity())
        true
    }

    override suspend fun getAll(): List<PersonalRoutine> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(routines: List<PersonalRoutine>) = database.withTransaction {
        dao.deleteAll()
        dao.insertAll(routines.map { it.toEntity() })
    }

    private fun PersonalRoutine.toEntity() =
        PersonalRoutineEntity(id, PersonalRoutineJson.encode(this).toString())

    private fun PersonalRoutineEntity.toDomain() =
        PersonalRoutineJson.decode(JSONObject(payload)).copy(id = id)
}
