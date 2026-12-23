package com.example.lifeos.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.NoteLinkRepository
import com.example.lifeos.domain.repository.NotebookRepository
import com.example.lifeos.domain.repository.TopicHistoryRepository
import com.example.lifeos.domain.usecase.ManageNoteLinksUseCase
import com.example.lifeos.ui.TaskScheduleSync
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class NoteLinksViewModel @Inject constructor(
    links: NoteLinkRepository,
    notebooks: NotebookRepository,
    private val history: TopicHistoryRepository,
    private val manage: ManageNoteLinksUseCase,
    private val schedule: TaskScheduleSync,
) : ViewModel() {
    val links = links.observeLinks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val notes = notebooks.observeNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    internal fun observeTopicRecords(kind: NoteLinkKind, id: Long) = history.observeTopicRecords(kind, id)

    internal fun write(
        onResult: (Boolean) -> Unit,
        block: suspend ManageNoteLinksUseCase.() -> Unit,
    ) {
        viewModelScope.launch {
            try {
                manage.block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                onResult(false)
                return@launch
            }
            onResult(true)
        }
    }

    internal fun unlinkTopicRecord(kind: NoteLinkKind, id: Long, task: Task, onResult: (Boolean) -> Unit) {
        write(onResult) {
            unlinkTopicRecord(kind, id, task.id)
            viewModelScope.launch { schedule.refreshWidget() }
        }
    }

    internal fun convert(note: Task, lines: Set<Int>, parentId: Long?, onResult: (Boolean) -> Unit) {
        write(onResult) {
            convert(note, lines, parentId)
            viewModelScope.launch { schedule.refreshWidget() }
        }
    }
}
