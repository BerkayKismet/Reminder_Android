package com.example.lifeos.domain

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task

/**
 * T10 toplu düzenleme: seçilen kayıtları tarih / alan / projeye taşıma.
 * Kısmi hatada yalnızca başarısız kimlikler seçimde kalır.
 */
object BulkEditRules {
    data class BatchResult(
        val succeededIds: Set<Long> = emptySet(),
        val failedIds: Set<Long> = emptySet(),
    ) {
        val hasSuccess: Boolean
            get() = succeededIds.isNotEmpty()

        val hasFailure: Boolean
            get() = failedIds.isNotEmpty()

        val isPartial: Boolean
            get() = hasSuccess && hasFailure

        val isEmpty: Boolean
            get() = succeededIds.isEmpty() && failedIds.isEmpty()
    }

    fun canMoveDate(task: Task): Boolean =
        !task.isInTrash &&
            !task.isCompleted &&
            !task.isArchived &&
            when (task.kind) {
                LifeItemKind.TASK,
                LifeItemKind.EVENT,
                LifeItemKind.REMINDER,
                -> true
                LifeItemKind.HABIT,
                LifeItemKind.NOTE,
                -> false
            }

    fun canMoveCategory(task: Task): Boolean = !task.isInTrash

    fun canMoveProject(task: Task): Boolean = !task.isInTrash

    /**
     * Başarılı kayıtlar seçimden çıkar; başarısızlar kalır.
     * Hepsi başarılıysa seçim modu kapanır.
     */
    fun selectionAfterBatch(result: BatchResult): SelectionAfterBatch =
        when {
            result.isEmpty -> SelectionAfterBatch.Unchanged
            result.hasFailure -> SelectionAfterBatch.Retain(result.failedIds)
            else -> SelectionAfterBatch.Exit
        }

    sealed interface SelectionAfterBatch {
        data object Unchanged : SelectionAfterBatch
        data object Exit : SelectionAfterBatch
        data class Retain(val ids: Set<Long>) : SelectionAfterBatch
    }
}
