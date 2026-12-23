package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.Notebook
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.flow.Flow

interface NotebookRepository {
    fun observeNotebooks(): Flow<List<Notebook>>
    fun observeNotes(): Flow<List<Task>>
    suspend fun getNotebooks(): List<Notebook>
    suspend fun createNotebook(title: String)
    suspend fun moveNote(noteId: Long, notebookId: Long?)
    suspend fun setPinned(noteId: Long, pinned: Boolean)
    suspend fun removeNotebook(notebookId: Long, destinationId: Long?)
    suspend fun replaceNotebooks(notebooks: List<Notebook>)
}
