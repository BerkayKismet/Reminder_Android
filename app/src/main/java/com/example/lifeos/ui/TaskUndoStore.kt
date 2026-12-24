package com.example.lifeos.ui

import com.example.lifeos.domain.model.Task
import dagger.hilt.android.scopes.ViewModelScoped
import javax.inject.Inject

/** Geri alma kaydının tek sahibi; tekli ve toplu silme aynı örneği paylaşır. */
@ViewModelScoped
class TaskUndoStore @Inject constructor() {
    var deletedTasks: List<Task> = emptyList()
        private set
    var completedTask: Task? = null
        private set

    fun holdDeleted(tasks: List<Task>) {
        completedTask = null
        deletedTasks = tasks
    }

    fun holdCompleted(task: Task) {
        deletedTasks = emptyList()
        completedTask = task
    }

    fun clearCompleted() {
        completedTask = null
    }

    fun clear() {
        deletedTasks = emptyList()
        completedTask = null
    }
}
