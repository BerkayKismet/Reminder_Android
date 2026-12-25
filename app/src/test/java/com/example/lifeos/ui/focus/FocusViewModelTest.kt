package com.example.lifeos.ui.focus

import com.example.lifeos.domain.model.FocusSession
import com.example.lifeos.domain.repository.FocusSessionRepository
import com.example.lifeos.ui.MainDispatcherRule
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class FocusViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = Sessions()
    private val messages = UserMessageCenter()
    // ViewModel kurulurken Main dispatcher gerekir; kural kurulduktan sonra oluşturulmalı.
    private val viewModel by lazy { FocusViewModel(repository, messages) }
    private val current get() = repository.session.value

    @Test
    fun startingSameTaskKeepsSessionAndOtherTaskReplacesIt() {
        viewModel.start(taskId = 1, workMinutes = 25)
        val first = current

        viewModel.start(taskId = 1, workMinutes = 50)
        assertEquals(first, current)

        viewModel.start(taskId = 2, workMinutes = 50)
        assertEquals(2L, current?.taskId)
    }

    @Test
    fun pauseResumeAndStopOnlyAffectTheirOwnTask() {
        viewModel.start(taskId = 1, workMinutes = 25)

        viewModel.pause(taskId = 9)
        viewModel.stop(taskId = 9)
        assertNotNull(current?.endsAtMillis)

        viewModel.pause(taskId = 1)
        assertNull(current?.endsAtMillis)

        viewModel.resume(taskId = 1)
        assertNotNull(current?.endsAtMillis)

        viewModel.stop(taskId = 1)
        assertNull(current)
    }

    @Test
    fun failedSaveShowsMessageAndNextActionSucceeds() {
        repository.fail = true
        viewModel.start(taskId = 1, workMinutes = 25)
        assertEquals(TaskUserMessage.FocusSaveFailed, messages.message.value)
        assertNull(current)

        repository.fail = false
        viewModel.start(taskId = 1, workMinutes = 25)
        assertEquals(1L, current?.taskId)
    }

    private class Sessions : FocusSessionRepository {
        override val session = MutableStateFlow<FocusSession?>(null)
        var fail = false

        override suspend fun update(transform: (FocusSession?) -> FocusSession?) {
            if (fail) throw IOException("disk")
            session.value = transform(session.value)
        }
    }
}
