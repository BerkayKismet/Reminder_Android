package com.example.lifeos.ui.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.TaskTemplateRules
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.repository.TaskTemplateRepository
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class TemplatesViewModel @Inject constructor(
    private val taskTemplateRepository: TaskTemplateRepository,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {

    val templates: StateFlow<List<TaskTemplate>> =
        taskTemplateRepository.templatesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun edit(templateId: String, name: String, title: String, description: String) {
        viewModelScope.launch {
            val current = taskTemplateRepository.templatesFlow.first()
            val source = current.find { it.id == templateId } ?: return@launch
            val edited = TaskTemplateRules.edit(
                template = source,
                name = name,
                title = title,
                description = description,
            ) ?: run {
                userMessageCenter.show(TaskUserMessage.TemplateSaveFailed)
                return@launch
            }
            runCatching { taskTemplateRepository.saveTemplate(edited) }
                .onSuccess { userMessageCenter.show(TaskUserMessage.TemplateSaved) }
                .onFailure { userMessageCenter.show(TaskUserMessage.TemplateSaveFailed) }
        }
    }

    fun duplicate(templateId: String) {
        viewModelScope.launch {
            val current = taskTemplateRepository.templatesFlow.first()
            val source = current.find { it.id == templateId } ?: return@launch
            if (current.size >= TaskTemplateRules.MAX_TEMPLATES) {
                userMessageCenter.show(TaskUserMessage.TemplateSaveFailed)
                return@launch
            }
            val copy = TaskTemplateRules.duplicate(
                source = source,
                existingNames = current.map { it.name },
            )
            val next = TaskTemplateRules.upsert(current, copy)
            runCatching { taskTemplateRepository.replaceAll(next) }
                .onSuccess { userMessageCenter.show(TaskUserMessage.TemplateDuplicated) }
                .onFailure { userMessageCenter.show(TaskUserMessage.TemplateSaveFailed) }
        }
    }

    fun moveUp(templateId: String) {
        reorder { TaskTemplateRules.moveUp(it, templateId) }
    }

    fun moveDown(templateId: String) {
        reorder { TaskTemplateRules.moveDown(it, templateId) }
    }

    fun delete(templateId: String) {
        viewModelScope.launch {
            runCatching { taskTemplateRepository.deleteTemplate(templateId) }
                .onSuccess { userMessageCenter.show(TaskUserMessage.TemplateDeleted) }
                .onFailure { userMessageCenter.show(TaskUserMessage.TemplateSaveFailed) }
        }
    }

    private fun reorder(transform: (List<TaskTemplate>) -> List<TaskTemplate>?) {
        viewModelScope.launch {
            val current = taskTemplateRepository.templatesFlow.first()
            val next = transform(current) ?: return@launch
            runCatching { taskTemplateRepository.replaceAll(next) }
                .onFailure { userMessageCenter.show(TaskUserMessage.TemplateSaveFailed) }
        }
    }
}
