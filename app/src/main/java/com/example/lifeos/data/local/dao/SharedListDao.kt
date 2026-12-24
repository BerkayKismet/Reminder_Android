package com.example.lifeos.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.lifeos.data.local.entity.SharedListEntity
import com.example.lifeos.domain.model.SharedListMembership
import kotlinx.coroutines.flow.Flow

@Dao
interface SharedListDao {
    @Query("SELECT * FROM shared_lists WHERE isArchived = 0 ORDER BY displayName ASC")
    fun observeActiveSharedLists(): Flow<List<SharedListEntity>>

    @Query("SELECT * FROM shared_lists ORDER BY displayName ASC")
    fun observeAllSharedLists(): Flow<List<SharedListEntity>>

    @Query("SELECT * FROM shared_lists ORDER BY displayName ASC")
    suspend fun getAllSharedLists(): List<SharedListEntity>

    @Query("SELECT * FROM shared_lists WHERE id = :id LIMIT 1")
    suspend fun getSharedListById(id: Long): SharedListEntity?

    @Query("SELECT * FROM shared_lists WHERE inviteCode = :inviteCode LIMIT 1")
    suspend fun getSharedListByInviteCode(inviteCode: String): SharedListEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM shared_lists WHERE sourcePackageId = :packageId)")
    suspend fun hasImportedPackage(packageId: String): Boolean

    @Query("SELECT * FROM shared_lists WHERE sharingId = :sharingId LIMIT 1")
    suspend fun getBySharingId(sharingId: String): SharedListEntity?

    @Insert
    suspend fun insertSharedList(list: SharedListEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSharedLists(lists: List<SharedListEntity>)

    @Query("UPDATE shared_lists SET sharingId = :sharingId, trackedRowsJson = :trackedRowsJson WHERE id = :id")
    suspend fun updateSharing(id: Long, sharingId: String, trackedRowsJson: String)

    @Query("""
        UPDATE shared_lists SET sharingPaused = 1, inviteExpiresAtEpochMs = 1,
            sharingId = NULL, trackedRowsJson = NULL, revokedPackageIdsJson = :revokedIds
        WHERE id = :id
    """)
    suspend fun pauseSharing(id: Long, revokedIds: String?)

    @Query("""
        UPDATE shared_lists SET sharingPaused = 0, inviteCode = :inviteCode,
            inviteExpiresAtEpochMs = :expiresAt
        WHERE id = :id
    """)
    suspend fun resumeSharing(id: Long, inviteCode: String, expiresAt: Long)

    @Query("SELECT revokedPackageIdsJson FROM shared_lists WHERE revokedPackageIdsJson IS NOT NULL")
    suspend fun revokedPackageIds(): List<String>

    @Query("""
        UPDATE shared_lists SET displayName = :displayName, inviteCode = :inviteCode,
            membership = :membership, inviteExpiresAtEpochMs = :inviteExpiresAtEpochMs,
            createdAt = :createdAt, isArchived = :isArchived
        WHERE id = :id AND sharingPaused = 0 AND inviteCode = :expectedInviteCode
    """)
    suspend fun updateListDetails(
        id: Long,
        expectedInviteCode: String,
        displayName: String,
        inviteCode: String,
        membership: SharedListMembership,
        inviteExpiresAtEpochMs: Long?,
        createdAt: Long,
        isArchived: Boolean,
    )

    @Update
    suspend fun updateSharedList(list: SharedListEntity)

    @Query("UPDATE shared_lists SET isArchived = :archived WHERE id = :id")
    suspend fun updateArchived(id: Long, archived: Boolean)

    @Delete
    suspend fun deleteSharedList(list: SharedListEntity)

    @Query("DELETE FROM shared_lists")
    suspend fun deleteAllSharedLists()
}
