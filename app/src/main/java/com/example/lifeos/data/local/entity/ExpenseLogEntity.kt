package com.example.lifeos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "expense_logs",
    indices = [
        Index(value = ["loggedAt"]),
        Index(value = ["createdAt"]),
        Index(value = ["categoryId"]),
        Index(value = ["linkedTaskId"]),
    ],
)
data class ExpenseLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amountMinor: Long,
    val currencyCode: String = "TRY",
    val note: String? = null,
    val merchant: String? = null,
    val loggedAt: LocalDate,
    val categoryId: Long? = null,
    val linkedTaskId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
