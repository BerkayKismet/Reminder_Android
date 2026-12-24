package com.example.lifeos.data.repository

import com.example.lifeos.data.local.dao.SharedListDao
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.repository.SharedListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultSharedListRepository @Inject constructor(
    private val sharedListDao: SharedListDao,
) : SharedListRepository {

    override fun observeActiveSharedLists(): Flow<List<SharedList>> =
        sharedListDao.observeActiveSharedLists().map { entities -> entities.map { it.toDomain() } }

    override fun observeAllSharedLists(): Flow<List<SharedList>> =
        sharedListDao.observeAllSharedLists().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllSharedLists(): List<SharedList> =
        sharedListDao.getAllSharedLists().map { it.toDomain() }

    override suspend fun getSharedListById(id: Long): SharedList? =
        sharedListDao.getSharedListById(id)?.toDomain()

    override suspend fun getSharedListByInviteCode(inviteCode: String): SharedList? =
        sharedListDao.getSharedListByInviteCode(inviteCode)?.toDomain()

    override suspend fun insertSharedList(list: SharedList): Long =
        sharedListDao.insertSharedList(list.toEntity())

    override suspend fun updateSharedList(list: SharedList, expectedInviteCode: String) =
        sharedListDao.updateListDetails(
            list.id, expectedInviteCode, list.displayName, list.inviteCode, list.membership,
            list.inviteExpiresAtEpochMs, list.createdAt, list.isArchived,
        )

    override suspend fun archiveSharedList(id: Long, archived: Boolean) =
        sharedListDao.updateArchived(id, archived)

    override suspend fun deleteSharedList(list: SharedList) =
        sharedListDao.deleteSharedList(list.toEntity())

    override suspend fun replaceAllSharedLists(lists: List<SharedList>) {
        sharedListDao.deleteAllSharedLists()
        if (lists.isNotEmpty()) {
            sharedListDao.insertSharedLists(lists.map { it.toEntity() })
        }
    }
}
