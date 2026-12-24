package com.example.lifeos.domain.model

data class SharedListPackage(
    val packageId: String,
    val displayName: String,
    val rows: List<Row>,
    val revisions: List<SharedListRevision>? = null,
) {
    data class Row(
        val title: String,
        val isCompleted: Boolean,
        val assignment: SharedTaskAssignment? = null,
        val shoppingItem: ShoppingItem? = null,
        val completion: SharedCompletion? = null,
    )

    init {
        require(isSharedListUuid(packageId))
        require(displayName.isNotBlank() && displayName.length <= MAX_TEXT_LENGTH)
        require(rows.size <= MAX_ROWS)
        require(rows.all { it.title.isNotBlank() && it.title.length <= MAX_TEXT_LENGTH })
        require(revisions != null || rows.none { it.assignment != null || it.shoppingItem != null || it.completion != null })
        require(rows.all { it.completion == null || it.isCompleted })
        revisions?.let { versions ->
            require(versions.size <= MAX_REVISIONS)
            require(versions.map { it.rowId }.toSet().size == versions.size)
            require(versions.map { it.revisionId }.toSet().size == versions.size)
            require(versions.mapNotNull { it.row } == rows)
        }
    }

    companion object {
        const val MAX_ROWS = 2_000
        const val MAX_REVISIONS = 20_000
        private const val MAX_TEXT_LENGTH = 4_096

        fun fromList(list: SharedList, tasks: List<Task>): SharedListPackage {
            require(!list.isArchived && list.id > 0)
            return SharedListPackage(newSharedListId(), list.displayName, shareableRows(list, tasks).values.map { it.copy(assignment = null, shoppingItem = null, completion = null) })
        }

        fun isShareableTask(task: Task): Boolean =
            task.kind == LifeItemKind.TASK && !task.isPrivate && !task.isArchived &&
                !task.isInTrash && !task.isSkipped &&
                !(task.isRepeating && task.id == task.seriesId && task.date == null)

        fun shareableRows(list: SharedList, tasks: List<Task>): Map<Long, Row> =
            tasks.asSequence()
                .filter { it.sharedListId == list.id && isShareableTask(it) }
                .sortedWith(compareBy(Task::manualOrder, Task::id))
                .associate { task ->
                    task.id to Row(
                        task.title, task.isCompleted, task.sharedAssignment, task.shoppingItem,
                        task.sharedCompletion.takeIf { task.isCompleted },
                    )
                }
    }
}
