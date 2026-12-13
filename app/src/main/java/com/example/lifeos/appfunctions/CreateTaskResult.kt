package com.example.lifeos.appfunctions

import androidx.appfunctions.AppFunctionSerializable

/** createQuickTask sonucu. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class CreateTaskResult(
    /** Oluşturulan görevin kimliği. */
    val taskId: Long,
    /** Görevin başlığı. */
    val title: String,
    /** Görevin tarihi (ISO-8601, yyyy-MM-dd). */
    val date: String,
)
