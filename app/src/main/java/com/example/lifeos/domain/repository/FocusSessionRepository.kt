package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.FocusSession
import kotlinx.coroutines.flow.Flow

interface FocusSessionRepository {
    val session: Flow<FocusSession?>
    suspend fun update(transform: (FocusSession?) -> FocusSession?)
}
