package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.NotebookEntity
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.Notebook
import com.example.lifeos.domain.repository.NotebookRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.map

class DefaultNotebookRepository @Inject constructor(
    private val database: TaskDatabase,
) : NotebookRepository {
    private val dao = database.notebookDao()

    override fun observeNotebooks() = dao.observeNotebooks().map { rows -> rows.map { it.toDomain() } }

    override fun observeNotes() = dao.observeNotes().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getNotebooks() = dao.getNotebooks().map { it.toDomain() }

    override suspend fun createNotebook(title: String) {
        val name = title.trim()
        require(name.isNotEmpty())
        dao.insert(NotebookEntity(title = name))
    }

    override suspend fun moveNote(noteId: Long, notebookId: Long?) {
        database.withTransaction {
            require(notebookId == null || dao.exists(notebookId))
            check(dao.moveNote(noteId, notebookId) == 1)
        }
    }

    override suspend fun setPinned(noteId: Long, pinned: Boolean) {
        check(dao.setPinned(noteId, pinned) == 1)
    }

    override suspend fun removeNotebook(notebookId: Long, destinationId: Long?) {
        database.withTransaction {
            require(notebookId != destinationId)
            require(dao.exists(notebookId))
            require(destinationId == null || dao.exists(destinationId))
            dao.moveNotebookContents(notebookId, destinationId)
            dao.delete(notebookId)
        }
    }

    override suspend fun replaceNotebooks(notebooks: List<Notebook>) {
        database.withTransaction {
            dao.deleteAll()
            dao.insertAll(notebooks.map { it.toEntity() })
        }
    }
}
