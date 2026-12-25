package com.example.lifeos.ui.templates

import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.repository.TaskTemplateRepository
import com.example.lifeos.ui.MainDispatcherRule
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TemplatesViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = Templates()
    private val messages = UserMessageCenter()
    // ViewModel kurulurken Main dispatcher gerekir; kural kurulduktan sonra oluşturulmalı.
    private val viewModel by lazy { TemplatesViewModel(repository, messages) }
    private val names get() = repository.templatesFlow.value.map { it.name }

    @Test
    fun duplicateAddsACopyAndMoveChangesOrder() {
        viewModel.duplicate("a")
        assertEquals(2 + 1, names.size)
        assertEquals(TaskUserMessage.TemplateDuplicated, messages.message.value)

        val before = repository.templatesFlow.value.map { it.id }
        viewModel.moveDown(before.first())
        assertEquals(before[1], repository.templatesFlow.value.first().id)
    }

    @Test
    fun failedDeleteReportsErrorAndKeepsTemplate() {
        repository.fail = true

        viewModel.delete("a")

        assertEquals(listOf("A", "B"), names)
        assertEquals(TaskUserMessage.TemplateSaveFailed, messages.message.value)
    }

    @Test
    fun editingWithBlankNameIsRejected() {
        viewModel.edit("a", name = " ", title = " ", description = "")

        assertEquals(listOf("A", "B"), names)
        assertEquals(TaskUserMessage.TemplateSaveFailed, messages.message.value)
    }

    private class Templates : TaskTemplateRepository {
        override val templatesFlow = MutableStateFlow(
            listOf(TaskTemplate("a", "A", "A görevi"), TaskTemplate("b", "B", "B görevi")),
        )
        var fail = false

        override suspend fun saveTemplate(template: TaskTemplate) {
            if (fail) throw IOException("disk")
            templatesFlow.value = templatesFlow.value.map { if (it.id == template.id) template else it }
        }

        override suspend fun deleteTemplate(templateId: String) {
            if (fail) throw IOException("disk")
            templatesFlow.value = templatesFlow.value.filterNot { it.id == templateId }
        }

        override suspend fun replaceAll(templates: List<TaskTemplate>) {
            if (fail) throw IOException("disk")
            templatesFlow.value = templates
        }
    }
}
