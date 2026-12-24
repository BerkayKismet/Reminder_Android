package com.example.lifeos.ui.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.device.DeviceReadinessReport
import com.example.lifeos.domain.repository.DeviceReadinessRepository
import com.example.lifeos.domain.usecase.GetDeviceReadinessUseCase
import com.example.lifeos.ui.TaskScheduleSync
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [visible] kapalıyken cihaz denetlenmez. */
data class DeviceCheckUiState(
    val visible: Boolean = false,
    val report: DeviceReadinessReport? = null,
    val busy: Boolean = false,
)

@HiltViewModel
class DeviceCheckViewModel @Inject constructor(
    private val repository: DeviceReadinessRepository,
    private val getDeviceReadiness: GetDeviceReadinessUseCase,
    private val scheduleSync: TaskScheduleSync,
    private val userMessageCenter: UserMessageCenter,
) : ViewModel() {
    private val state = MutableStateFlow(DeviceCheckUiState())
    val uiState = state.asStateFlow()
    private var job: Job? = null

    init {
        viewModelScope.launch {
            repository.checkPending.collect { pending ->
                if (pending) {
                    state.update { it.copy(visible = true) }
                    refresh()
                }
            }
        }
    }

    fun open() {
        state.update { it.copy(visible = true) }
        refresh()
    }

    fun close() {
        job?.cancel()
        state.value = DeviceCheckUiState()
        repository.setCheckPending(false)
    }

    /** Sonradan verilen izinlerin alarm ve bölge kayıtları da yeniden kurulur. */
    fun refresh() {
        if (!state.value.visible) return
        job?.cancel()
        state.update { it.copy(busy = true) }
        job = viewModelScope.launch {
            try {
                scheduleSync.reschedulePending()
                val report = getDeviceReadiness()
                state.update { it.copy(report = report, busy = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                state.update { it.copy(busy = false) }
                userMessageCenter.show(TaskUserMessage.DeviceCheckFailed)
            }
        }
    }
}
