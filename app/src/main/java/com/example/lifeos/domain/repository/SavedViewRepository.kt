package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.SavedView
import kotlinx.coroutines.flow.Flow

interface SavedViewRepository {
    val viewsFlow: Flow<List<SavedView>>

    suspend fun saveView(view: SavedView)
    suspend fun deleteView(viewId: String)
}
