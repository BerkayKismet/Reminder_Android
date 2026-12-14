package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.TaskTemplate
import kotlinx.coroutines.flow.Flow

interface TaskTemplateRepository {
    val templatesFlow: Flow<List<TaskTemplate>>

    suspend fun saveTemplate(template: TaskTemplate)

    suspend fun deleteTemplate(templateId: String)

    /** T11: kitaplık sırasını olduğu gibi kalıcılaştırır. */
    suspend fun replaceAll(templates: List<TaskTemplate>)
}
