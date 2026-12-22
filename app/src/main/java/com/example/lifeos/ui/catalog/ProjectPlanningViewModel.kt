package com.example.lifeos.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.MilestonePreview
import com.example.lifeos.domain.ProjectTemplatePreview
import com.example.lifeos.domain.usecase.ApplyProjectPlanUseCase
import com.example.lifeos.domain.usecase.ProjectPlanChangedException
import com.example.lifeos.ui.TaskScheduleSync
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ProjectPlanningStatus { IDLE, SAVING, CHANGED, FAILED }

@HiltViewModel
class ProjectPlanningViewModel @Inject constructor(
    private val apply: ApplyProjectPlanUseCase,
    private val schedule: TaskScheduleSync,
    private val messages: UserMessageCenter,
) : ViewModel() {
    private val mutableStatus = MutableStateFlow(ProjectPlanningStatus.IDLE)
    val status = mutableStatus.asStateFlow()

    fun save(preview: MilestonePreview, onSaved: () -> Unit) = write(
        operation = { apply.saveMilestone(preview) },
        onSaved = { changed ->
            onSaved()
            if (changed.isNotEmpty()) {
                val movedIds = preview.changes.filter { it.before.date != it.after.date }
                    .map { it.after.id }.toSet()
                val moved = changed.filter { it.id in movedIds }
                try {
                    if (moved.isNotEmpty()) {
                        schedule.cancelAll(movedIds)
                        schedule.reschedule(moved)
                        schedule.syncGeofences()
                    }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    messages.show(TaskUserMessage.TaskUpdatedAlarmSyncFailed)
                }
                schedule.refreshWidget()
            }
        },
    )

    fun remove(projectId: Long, milestoneId: String, onSaved: () -> Unit) = write(
        operation = { apply.removeMilestone(projectId, milestoneId) },
        onSaved = { onSaved() },
    )

    fun create(preview: ProjectTemplatePreview, onCreated: (Long) -> Unit) = write(
        operation = { apply.createFromTemplate(preview) },
        onSaved = { id ->
            onCreated(id)
            schedule.refreshWidget()
        },
    )

    fun clearError() {
        if (mutableStatus.value != ProjectPlanningStatus.SAVING) {
            mutableStatus.value = ProjectPlanningStatus.IDLE
        }
    }

    private fun <T> write(operation: suspend () -> T, onSaved: suspend (T) -> Unit) {
        if (mutableStatus.value == ProjectPlanningStatus.SAVING) return
        mutableStatus.value = ProjectPlanningStatus.SAVING
        viewModelScope.launch {
            val result = try {
                operation()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: ProjectPlanChangedException) {
                mutableStatus.value = ProjectPlanningStatus.CHANGED
                return@launch
            } catch (_: Exception) {
                mutableStatus.value = ProjectPlanningStatus.FAILED
                return@launch
            }
            mutableStatus.value = ProjectPlanningStatus.IDLE
            onSaved(result)
        }
    }
}
