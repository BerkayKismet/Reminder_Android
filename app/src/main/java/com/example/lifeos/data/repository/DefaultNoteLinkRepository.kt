package com.example.lifeos.data.repository

import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.repository.NoteLinkRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.map

class DefaultNoteLinkRepository @Inject constructor(database: TaskDatabase) : NoteLinkRepository {
    private val dao = database.noteLinkDao()

    override fun observeLinks() = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun add(link: NoteLink) = dao.insert(link.toEntity())

    override suspend fun remove(link: NoteLink) = dao.delete(link.toEntity())
}
