package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.SharedList
import kotlinx.coroutines.flow.Flow

interface SharedListRepository {
    fun observeActiveSharedLists(): Flow<List<SharedList>>
    fun observeAllSharedLists(): Flow<List<SharedList>>
    suspend fun getAllSharedLists(): List<SharedList>
    suspend fun getSharedListById(id: Long): SharedList?
    suspend fun getSharedListByInviteCode(inviteCode: String): SharedList?
    suspend fun insertSharedList(list: SharedList): Long
    suspend fun updateSharedList(list: SharedList, expectedInviteCode: String)
    suspend fun archiveSharedList(id: Long, archived: Boolean = true)
    suspend fun deleteSharedList(list: SharedList)
    suspend fun replaceAllSharedLists(lists: List<SharedList>)
}
