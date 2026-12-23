package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.flow.Flow

interface TopicHistoryRepository {
    fun observeTopicRecords(kind: NoteLinkKind, id: Long): Flow<List<Task>>
}
