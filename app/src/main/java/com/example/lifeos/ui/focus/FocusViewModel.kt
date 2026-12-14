package com.example.lifeos.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifeos.domain.FocusCycleAdvance
import com.example.lifeos.domain.FocusCycleRules
import com.example.lifeos.domain.model.FocusSession
import com.example.lifeos.domain.repository.FocusSessionRepository
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusUiState(val session: FocusSession? = null, val ready: Boolean = false)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val repository: FocusSessionRepository,
    private val messages: UserMessageCenter,
) : ViewModel() {
    val uiState = repository.session.map { FocusUiState(it, ready = true) }
        .catch { error ->
            if (error !is IOException) throw error
            messages.show(TaskUserMessage.FocusSaveFailed)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusUiState())

    fun start(
        taskId: Long,
        workMinutes: Int,
        breakMinutes: Int = FocusCycleRules.DEFAULT_BREAK_MINUTES,
        rounds: Int = FocusCycleRules.DEFAULT_ROUNDS,
    ) = update { current ->
        if (current?.taskId == taskId) {
            current
        } else {
            FocusCycleRules.createSession(
                taskId = taskId,
                workMinutes = workMinutes,
                breakMinutes = breakMinutes,
                rounds = rounds,
                nowMillis = System.currentTimeMillis(),
            )
        }
    }

    fun pause(taskId: Long) = update { current ->
        if (current?.taskId == taskId) current.pause(System.currentTimeMillis()) else current
    }

    fun resume(taskId: Long) = update { current ->
        if (current?.taskId == taskId && current.endsAtMillis == null) {
            current.resume(System.currentTimeMillis())
        } else {
            current
        }
    }

    fun stop(taskId: Long) = update { current -> current?.takeUnless { it.taskId == taskId } }

    /** Faz süresi bitti: mola / sonraki tur / tüm turlar bitti. */
    fun advancePhase(taskId: Long) = update { current ->
        if (current?.taskId != taskId) return@update current
        when (val next = FocusCycleRules.advanceAfterPhaseEnd(current, System.currentTimeMillis())) {
            is FocusCycleAdvance.Continue -> next.session
            is FocusCycleAdvance.AllDone -> next.session
            is FocusCycleAdvance.Unchanged -> next.session
        }
    }

    /** Molayı atla — görevi tamamlamaz. */
    fun skipBreak(taskId: Long) = update { current ->
        if (current?.taskId != taskId) return@update current
        when (val next = FocusCycleRules.skipBreak(current, System.currentTimeMillis())) {
            is FocusCycleAdvance.Continue -> next.session
            is FocusCycleAdvance.AllDone -> next.session
            is FocusCycleAdvance.Unchanged -> next.session
        }
    }

    private fun update(transform: (FocusSession?) -> FocusSession?) {
        viewModelScope.launch {
            try {
                repository.update(transform)
            } catch (_: IOException) {
                messages.show(TaskUserMessage.FocusSaveFailed)
            }
        }
    }
}
