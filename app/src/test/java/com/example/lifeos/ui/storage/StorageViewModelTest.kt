package com.example.lifeos.ui.storage

import com.example.lifeos.domain.FakeAssetRepository
import com.example.lifeos.domain.FakePersonRepository
import com.example.lifeos.domain.FakeTaskRepository
import com.example.lifeos.domain.storage.DiskFileRef
import com.example.lifeos.domain.usecase.InspectStorageUseCase
import com.example.lifeos.domain.usecase.StorageAttachments
import com.example.lifeos.domain.usecase.UpsertProjectUseCaseTest
import com.example.lifeos.ui.MainDispatcherRule
import com.example.lifeos.ui.TaskUserMessage
import com.example.lifeos.ui.UserMessageCenter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class StorageViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val attachments = StorageAttachments().apply {
        disk += DiskFileRef("attachments/orphan.pdf", 20)
    }
    private val messages = UserMessageCenter()
    private val viewModel by lazy {
        StorageViewModel(
            InspectStorageUseCase(
                attachments,
                FakeTaskRepository(),
                FakePersonRepository(),
                FakeAssetRepository(),
                UpsertProjectUseCaseTest.FakeProjectRepository(),
            ),
            messages,
        )
    }

    @Test
    fun nothingIsDeletedUntilPreviewIsConfirmed() {
        viewModel.onAction(StorageUserAction.RequestCleanupPreview)
        viewModel.onAction(StorageUserAction.CancelCleanupPreview)
        viewModel.onAction(StorageUserAction.ConfirmCleanup)
        assertEquals(emptyList<String>(), attachments.deleted)

        viewModel.onAction(StorageUserAction.RequestCleanupPreview)
        viewModel.onAction(StorageUserAction.ConfirmCleanup)

        assertEquals(listOf("attachments/orphan.pdf"), attachments.deleted)
        assertEquals(TaskUserMessage.StorageCleanupSuccess(1), messages.message.value)
        assertNull(viewModel.uiState.value.cleanupPreview)
    }
}
