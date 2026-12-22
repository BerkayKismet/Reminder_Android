package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.isOpenPrerequisite
import com.example.lifeos.domain.model.prerequisiteIds
import com.example.lifeos.domain.repository.TaskRepository

internal class TaskPrerequisiteCycle(val taskTitle: String, val prerequisiteTitle: String) :
    IllegalArgumentException()

// Validate and save in the same transaction so simultaneous edits cannot introduce a cycle.
internal suspend fun TaskRepository.validatePrerequisites(task: Task): Task {
    val ids = task.prerequisiteIds.filter { it > 0 }
    if (ids.isEmpty()) return task.copy(blockedByTaskId = null, additionalPrerequisiteIds = emptyList())
    val existing = mutableMapOf<Long, Task?>()
    suspend fun find(id: Long): Task? {
        if (id !in existing) existing[id] = getTaskById(id)
        return existing[id]
    }

    val prerequisites = ids.mapNotNull { if (it == task.id) task else find(it) }
    for (prerequisite in prerequisites) {
        val pending = ArrayDeque<Long>()
        val visited = mutableSetOf<Long>()
        pending.add(prerequisite.id)
        while (pending.isNotEmpty()) {
            val id = pending.removeFirst()
            if (!visited.add(id)) continue
            if (id == task.id) throw TaskPrerequisiteCycle(task.title, prerequisite.title)
            find(id)?.prerequisiteIds?.let(pending::addAll)
        }
    }
    return task.copy(
        blockedByTaskId = prerequisites.firstOrNull()?.id,
        additionalPrerequisiteIds = prerequisites.drop(1).map(Task::id),
    )
}

internal suspend fun TaskRepository.openPrerequisites(task: Task): List<Task> =
    task.prerequisiteIds.mapNotNull { getTaskById(it)?.takeIf(Task::isOpenPrerequisite) }
