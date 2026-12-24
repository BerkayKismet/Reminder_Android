package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.SharedListChoice
import com.example.lifeos.domain.model.SharedListExport
import com.example.lifeos.domain.model.SharedListMerge
import com.example.lifeos.domain.model.SharedListMergeResult
import com.example.lifeos.domain.model.SharedListPackage

import com.example.lifeos.domain.model.SharedTaskAssignment

class SharedListPreviewChangedException : IllegalStateException()

class SharedListAccessEndedException : IllegalStateException()

interface SharedListPackageRepository {
    suspend fun updateAssignment(listId: Long, taskId: Long, expected: SharedTaskAssignment?, assignment: SharedTaskAssignment?)
    suspend fun pauseSharing(listId: Long)
    suspend fun resumeSharing(listId: Long)
    suspend fun prepare(listId: Long): SharedListExport
    suspend fun write(uri: String, export: SharedListExport)
    suspend fun read(uri: String): SharedListPackage
    suspend fun previewMerge(snapshot: SharedListPackage): SharedListMerge?
    suspend fun importPackage(snapshot: SharedListPackage): Boolean
    suspend fun merge(preview: SharedListMerge, choices: Map<String, SharedListChoice>): SharedListMergeResult
}
