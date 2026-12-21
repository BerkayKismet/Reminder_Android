package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.backup.IcsImportPreview
import com.example.lifeos.domain.backup.IcsImportResult
import com.example.lifeos.domain.backup.IcsImportStatus
import com.example.lifeos.domain.backup.previewIcsImport
import com.example.lifeos.domain.repository.TaskRepository
import javax.inject.Inject

class ApplyIcsImportUseCase @Inject constructor(private val tasks: TaskRepository) {
    suspend operator fun invoke(preview: IcsImportPreview, categoryId: Long): IcsImportResult =
        tasks.withTaskTransaction {
            val current = previewIcsImport(preview.entries.map { it.event }, tasks.getAllTasks())
            if (current != preview) return@withTaskTransaction IcsImportResult.ReviewAgain(current)

            val written = current.entries.mapNotNull { entry ->
                when (entry.status) {
                    IcsImportStatus.NEW -> tasks.insertTask(entry.importedTask(categoryId))
                    IcsImportStatus.CHANGED -> entry.importedTask(categoryId).also { tasks.updateTask(it) }
                    IcsImportStatus.DUPLICATE -> null
                }
            }
            IcsImportResult.Applied(written)
        }
}
