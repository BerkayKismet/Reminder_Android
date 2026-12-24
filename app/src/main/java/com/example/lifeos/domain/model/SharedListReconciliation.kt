package com.example.lifeos.domain.model

import java.util.UUID

data class SharedListRevision(
    val rowId: String,
    val revisionId: String,
    val ancestors: Set<String>,
    val row: SharedListPackage.Row?,
) {
    init {
        require(isSharedListUuid(rowId) && isSharedListUuid(revisionId))
        require(revisionId !in ancestors && ancestors.all(::isSharedListUuid))
    }

    fun revise(value: SharedListPackage.Row?, other: SharedListRevision? = null) = copy(
        revisionId = newSharedListId(),
        ancestors = ancestors + revisionId + (other?.ancestors.orEmpty()) +
            listOfNotNull(other?.revisionId),
        row = value,
    )
}

data class SharedListTrackedRow(val taskId: Long?, val revision: SharedListRevision)

data class SharedListLocalSnapshot(
    val listId: Long,
    val displayName: String,
    val packageId: String?,
    val tracked: List<SharedListTrackedRow>,
    val active: Map<Long, SharedListPackage.Row>,
    val inviteCode: String? = null,
) {
    fun capture(): List<SharedListTrackedRow> {
        val knownTasks = tracked.mapNotNullTo(mutableSetOf()) { it.taskId }
        val existing = tracked.map { entry ->
            val row = active[entry.taskId]
            if (row == entry.revision.row) entry
            else entry.copy(revision = entry.revision.revise(row))
        }
        return existing + active.filterKeys { it !in knownTasks }.map { (taskId, row) ->
            SharedListTrackedRow(taskId, SharedListRevision(newSharedListId(), newSharedListId(), emptySet(), row))
        }
    }
}

data class SharedListExport(
    val local: SharedListLocalSnapshot,
    val captured: List<SharedListTrackedRow>,
    val snapshot: SharedListPackage,
)

enum class SharedListChoice { LOCAL, INCOMING }

data class SharedListChange(
    val local: SharedListRevision?,
    val incoming: SharedListRevision,
) {
    val isConflict: Boolean
        get() = local != null && local.row != incoming.row && local.revisionId !in incoming.ancestors

    fun resolve(choice: SharedListChoice?): SharedListRevision {
        val previous = local ?: return incoming
        if (previous.revisionId in incoming.ancestors) return incoming
        val value = when {
            !isConflict -> previous.row
            choice == SharedListChoice.LOCAL -> previous.row
            choice == SharedListChoice.INCOMING -> incoming.row
            else -> error("Shared list conflict requires a choice")
        }
        return previous.revise(value, incoming)
    }
}

data class SharedListMerge(
    val local: SharedListLocalSnapshot,
    val captured: List<SharedListTrackedRow>,
    val changes: List<SharedListChange>,
) {
    companion object {
        fun preview(local: SharedListLocalSnapshot, incoming: List<SharedListRevision>): SharedListMerge {
            val captured = local.capture()
            val byRow = captured.associateBy { it.revision.rowId }
            val changes = incoming.mapNotNull { revision ->
                val previous = byRow[revision.rowId]?.revision
                when {
                    previous?.revisionId == revision.revisionId -> {
                        require(previous == revision)
                        null
                    }
                    previous != null && revision.revisionId in previous.ancestors -> null
                    else -> SharedListChange(previous, revision)
                }
            }
            return SharedListMerge(local, captured, changes)
        }
    }
}

data class SharedListMergeResult(val deleted: List<Long>, val updated: List<Task>)

internal fun newSharedListId(): String = UUID.randomUUID().toString()

internal fun isSharedListUuid(value: String): Boolean =
    value.length == 36 && runCatching { UUID.fromString(value).toString() == value }.getOrDefault(false)
