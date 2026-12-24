package com.example.lifeos.domain

import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.repository.SharedListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Use case testleri için bellek içi [SharedListRepository]. */
class FakeSharedListRepository : SharedListRepository {
    private val lists = mutableListOf<SharedList>()
    private val flow = MutableStateFlow<List<SharedList>>(emptyList())
    private var nextId = 1L

    private fun publish() {
        flow.value = lists.sortedBy { it.displayName }
    }

    override fun observeActiveSharedLists(): Flow<List<SharedList>> =
        MutableStateFlow(lists.filter { !it.isArchived }.sortedBy { it.displayName })

    override fun observeAllSharedLists(): Flow<List<SharedList>> = flow

    override suspend fun getAllSharedLists(): List<SharedList> = lists.toList()

    override suspend fun getSharedListById(id: Long): SharedList? = lists.find { it.id == id }

    override suspend fun getSharedListByInviteCode(inviteCode: String): SharedList? =
        lists.find { it.inviteCode.equals(inviteCode, ignoreCase = true) }

    override suspend fun insertSharedList(list: SharedList): Long {
        val id = if (list.id == 0L) nextId++ else list.id
        lists.removeAll { it.id == id }
        lists += list.copy(id = id)
        publish()
        return id
    }

    override suspend fun updateSharedList(list: SharedList, expectedInviteCode: String) {
        val index = lists.indexOfFirst { it.id == list.id && it.inviteCode == expectedInviteCode && !it.sharingPaused }
        if (index < 0) return
        lists[index] = list
        publish()
    }

    override suspend fun archiveSharedList(id: Long, archived: Boolean) {
        val index = lists.indexOfFirst { it.id == id }
        if (index >= 0) {
            lists[index] = lists[index].copy(isArchived = archived)
            publish()
        }
    }

    override suspend fun deleteSharedList(list: SharedList) {
        lists.removeAll { it.id == list.id }
        publish()
    }

    override suspend fun replaceAllSharedLists(lists: List<SharedList>) {
        this.lists.clear()
        this.lists += lists
        nextId = (lists.maxOfOrNull { it.id } ?: 0L) + 1L
        publish()
    }
}
