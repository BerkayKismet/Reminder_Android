package com.example.lifeos.ui.attachment

import androidx.lifecycle.ViewModel
import com.example.lifeos.domain.attachment.DocumentCrop
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.usecase.ScanDocumentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
internal class DocumentToolsViewModel @Inject constructor(
    private val scanDocument: ScanDocumentUseCase,
) : ViewModel() {
    suspend fun recognize(attachment: Attachment, page: Int): String =
        scanDocument.recognizePage(attachment, page)

    suspend fun saveText(attachment: Attachment, page: Int, text: String): Boolean =
        scanDocument.saveText(attachment, page, text)

    suspend fun saveCrop(attachment: Attachment, crop: DocumentCrop, name: String): Attachment? =
        scanDocument.saveCrop(attachment, crop, name)
}
