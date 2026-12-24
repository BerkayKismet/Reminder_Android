package com.example.lifeos.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.R
import com.example.lifeos.domain.model.SharedListChoice
import com.example.lifeos.domain.model.SharedListExport
import com.example.lifeos.domain.model.SharedListMerge
import com.example.lifeos.domain.model.SharedListPackage
import com.example.lifeos.domain.model.SharedTaskAssignment
import com.example.lifeos.domain.model.ShoppingItem
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.usecase.ManageShoppingListUseCase
import com.example.lifeos.domain.repository.SharedListAccessEndedException
import com.example.lifeos.domain.repository.SharedListPackageRepository
import com.example.lifeos.domain.repository.SharedListPreviewChangedException
import com.example.lifeos.ui.TaskScheduleSync
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class SharedListPackagePreview(
    val snapshot: SharedListPackage,
    val export: SharedListExport? = null,
    val merge: SharedListMerge? = null,
    val choices: Map<String, SharedListChoice> = emptyMap(),
)

internal data class SharedListPackageUiState(
    val preview: SharedListPackagePreview? = null,
    val busy: Boolean = false,
    val message: Int? = null,
)

@HiltViewModel
class SharedListPackageViewModel @Inject constructor(
    private val packages: SharedListPackageRepository,
    private val schedule: TaskScheduleSync,
    private val shopping: ManageShoppingListUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(SharedListPackageUiState())
    internal val state = mutableState.asStateFlow()

    internal fun saveShoppingItem(
        listId: Long,
        title: String,
        item: ShoppingItem,
        editing: Task?,
        separate: Boolean,
        mergeWith: Task?,
        onResult: (Task?) -> Unit,
    ) = operate(R.string.shopping_save_failed) {
        val match = if (editing == null) shopping.add(listId, title, item, separate, mergeWith)
        else {
            shopping.update(listId, editing, title, item)
            null
        }
        onResult(match)
    }

    internal fun copyShoppingList(
        listId: Long,
        selected: Set<Long>,
        name: String,
        onCreated: (Long) -> Unit,
    ) = operate(R.string.shopping_copy_failed) {
        onCreated(shopping.copyToNewList(listId, selected, name))
    }

    fun updateAssignment(
        listId: Long,
        taskId: Long,
        expected: SharedTaskAssignment?,
        assignment: SharedTaskAssignment?,
        onSaved: () -> Unit,
    ) = operate(R.string.family_assignment_save_failed) {
        packages.updateAssignment(listId, taskId, expected, assignment)
        onSaved()
    }

    fun pauseSharing(listId: Long) = operate(R.string.shared_list_access_failed) {
        packages.pauseSharing(listId)
        finish(R.string.shared_list_access_paused)
    }

    fun resumeSharing(listId: Long) = operate(R.string.shared_list_access_failed) {
        packages.resumeSharing(listId)
        finish(R.string.shared_list_access_resumed)
    }

    fun prepare(listId: Long) = operate(R.string.shared_list_package_prepare_failed) {
        val export = packages.prepare(listId)
        show(SharedListPackagePreview(export.snapshot, export = export))
    }

    fun open(uri: String) = operate(R.string.shared_list_package_open_failed) {
        val snapshot = packages.read(uri)
        show(SharedListPackagePreview(snapshot, merge = packages.previewMerge(snapshot)))
    }

    fun save(uri: String) {
        val export = state.value.preview?.export ?: return
        operate(R.string.shared_list_package_save_failed) {
            try {
                packages.write(uri, export)
                finish(R.string.shared_list_package_saved)
            } catch (_: SharedListPreviewChangedException) {
                val latest = packages.prepare(export.local.listId)
                show(SharedListPackagePreview(latest.snapshot, export = latest), R.string.shared_list_preview_changed)
            }
        }
    }

    fun add() {
        val preview = state.value.preview?.takeIf { it.export == null } ?: return
        val merge = preview.merge
        operate(if (merge == null) R.string.shared_list_package_add_failed else R.string.shared_list_merge_failed) {
            try {
                if (merge == null) {
                    val imported = packages.importPackage(preview.snapshot)
                    finish(if (imported) R.string.shared_list_package_added else R.string.shared_list_package_exists)
                    if (imported) schedule.refreshWidget()
                } else {
                    val result = packages.merge(merge, preview.choices)
                    finish(R.string.shared_list_merge_applied)
                    schedule.cancelAll(result.deleted)
                    schedule.cancelGeofences(result.deleted)
                    result.updated.forEach { schedule.syncAfterCompletion(it, it.isCompleted) }
                    if (result.updated.isNotEmpty() || result.deleted.isNotEmpty()) {
                        schedule.syncGeofences()
                        schedule.syncDailyDigest()
                    }
                    schedule.refreshWidget()
                }
            } catch (_: SharedListPreviewChangedException) {
                val latest = packages.previewMerge(preview.snapshot)
                show(preview.copy(merge = latest, choices = emptyMap()), R.string.shared_list_preview_changed)
            }
        }
    }

    fun choose(rowId: String, choice: SharedListChoice) {
        if (state.value.busy) return
        mutableState.update { state ->
            state.copy(preview = state.preview?.let { it.copy(choices = it.choices + (rowId to choice)) })
        }
    }

    private fun show(preview: SharedListPackagePreview, message: Int? = null) =
        mutableState.update { it.copy(preview = preview, message = message) }

    fun dismiss() {
        if (!state.value.busy) mutableState.update { it.copy(preview = null, message = null) }
    }

    fun clearMessage() = mutableState.update { it.copy(message = null) }

    private fun finish(message: Int) = mutableState.update { it.copy(preview = null, message = message) }

    private fun operate(errorMessage: Int, action: suspend () -> Unit) {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: SharedListAccessEndedException) {
                finish(R.string.shared_list_access_revoked)
            } catch (_: Exception) {
                mutableState.update { it.copy(message = errorMessage) }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }
}
