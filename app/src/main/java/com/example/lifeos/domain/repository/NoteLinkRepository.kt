package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.NoteLink
import kotlinx.coroutines.flow.Flow

interface NoteLinkRepository {
    fun observeLinks(): Flow<List<NoteLink>>
    suspend fun add(link: NoteLink)
    suspend fun remove(link: NoteLink)
}
