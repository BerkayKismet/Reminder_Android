package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.ShoppingItem
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.shoppingKey
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

class ManageShoppingListUseCase @Inject constructor(
    private val tasks: TaskRepository,
    private val lists: SharedListRepository,
    private val categories: CategoryRepository,
    private val createList: CreateSharedListUseCase,
) {
    suspend fun add(
        listId: Long,
        title: String,
        item: ShoppingItem,
        separate: Boolean = false,
        mergeWith: Task? = null,
    ): Task? = tasks.withTaskTransaction {
        val name = title.trim()
        require(name.isNotEmpty() && name.length <= 4096)
        val list = checkNotNull(lists.getSharedListById(listId))
        check(!list.isArchived)
        val candidates = tasks.getTasksBySharedListId(listId).filter {
            SharedListPackage.isShareableTask(it) && !it.isCompleted &&
                shoppingKey(it.title) == shoppingKey(name) && it.shoppingItem?.combinedWith(item) != null
        }
        if (mergeWith != null) {
            val current = candidates.firstOrNull { it.id == mergeWith.id }
            check(current != null && current.shoppingItem == mergeWith.shoppingItem)
            tasks.updateTask(current.copy(shoppingItem = checkNotNull(current.shoppingItem?.combinedWith(item))))
        } else {
            val candidate = candidates.minByOrNull(Task::id)
            if (!separate && candidate != null) return@withTaskTransaction candidate
            val categoryId = categories.getAllCategoriesSync().firstOrNull()?.id
                ?: categories.insertCategory(Category(name = list.displayName, color = 0xFF607D8B))
            insert(listId, name, categoryId, item)
        }
        null
    }

    suspend fun update(listId: Long, expected: Task, title: String, item: ShoppingItem) {
        tasks.withTaskTransaction {
            val current = checkNotNull(tasks.getTaskById(expected.id))
            val name = title.trim()
            require(name.isNotEmpty() && name.length <= 4096)
            check(lists.getSharedListById(listId)?.isArchived == false)
            check(current.sharedListId == listId && SharedListPackage.isShareableTask(current))
            check(current.title == expected.title && current.shoppingItem == expected.shoppingItem)
            tasks.updateTask(current.copy(title = name, shoppingItem = item))
        }
    }

    suspend fun copyToNewList(sourceId: Long, selectedIds: Set<Long>, name: String): Long =
        tasks.withTaskTransaction {
            require(selectedIds.isNotEmpty() && name.trim().length in 1..4096)
            check(lists.getSharedListById(sourceId) != null)
            val selected = tasks.getTasksBySharedListId(sourceId)
                .filter { it.id in selectedIds && SharedListPackage.isShareableTask(it) }
            check(selected.size == selectedIds.size)
            val list = checkNotNull(createList(name))
            selected.forEach { source ->
                insert(list.id, source.title, source.categoryId, source.shoppingItem)
            }
            list.id
        }

    private suspend fun insert(listId: Long, name: String, categoryId: Long, item: ShoppingItem?) {
        tasks.insertTask(
            Task(
                title = name,
                categoryId = categoryId,
                sharedListId = listId,
                shoppingItem = item,
                hasNotification = false,
                manualOrder = tasks.nextManualOrder(null),
                gtdStatus = GtdStatus.NEXT,
            ),
        )
    }
}
