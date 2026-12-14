package com.example.lifeos.domain

import com.example.lifeos.domain.model.FamilyBoard
import com.example.lifeos.domain.model.FamilyBoardItem
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListActivity
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

/**
 * Paylaşılan liste aktivite özeti — push yok; yerel görev durumundan türetilir.
 */
object SharedListActivityComposer {
    const val MAX_RECENT_COMPLETED: Int = 5

    fun compose(
        lists: Collection<SharedList>,
        tasksByListId: Map<Long, List<Task>>,
        maxRecentCompleted: Int = MAX_RECENT_COMPLETED,
    ): FamilyBoard {
        val activeLists = lists.filter { !it.isArchived }
        if (activeLists.isEmpty()) return FamilyBoard()
        val byId = activeLists.associateBy { it.id }

        val openItems = activeLists.flatMap { list ->
            tasksByListId[list.id].orEmpty()
                .filter { !it.isCompleted && !it.isArchived }
                .map { task -> FamilyBoardItem(task = task, sharedList = list) }
        }.sortedWith(
            compareBy<FamilyBoardItem> { it.task.date ?: LocalDate.MAX }
                .thenBy { it.task.title.lowercase() },
        )

        val recentCompleted = activeLists.flatMap { list ->
            tasksByListId[list.id].orEmpty()
                .filter { it.isCompleted && !it.isArchived }
                .map { task -> FamilyBoardItem(task = task, sharedList = list) }
        }.sortedByDescending { it.task.createdAt }
            .take(maxRecentCompleted.coerceAtLeast(0))

        val listActivities = activeLists.map { list ->
            val linked = tasksByListId[list.id].orEmpty().filterNot { it.isArchived }
            val open = linked.count { !it.isCompleted }
            val completed = linked.count { it.isCompleted }
            val latest = linked.maxByOrNull { it.createdAt }
            SharedListActivity(
                sharedListId = list.id,
                openCount = open,
                completedCount = completed,
                latestTitle = latest?.title,
                latestCreatedAt = latest?.createdAt,
            )
        }.sortedBy { byId.getValue(it.sharedListId).displayName.lowercase() }

        return FamilyBoard(
            openItems = openItems,
            recentCompleted = recentCompleted,
            listActivities = listActivities,
        )
    }
}
