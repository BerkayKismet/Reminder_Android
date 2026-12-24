package com.example.lifeos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "people",
    indices = [
        Index(value = ["isArchived"]),
        Index(value = ["displayName"]),
        Index(value = ["contactsLookupKey"]),
        Index(value = ["importBatchId"]),
    ],
)
data class PersonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val displayName: String,
    val relationLabel: String? = null,
    val birthday: LocalDate? = null,
    val notes: String? = null,
    val lastContactAt: LocalDate? = null,
    val preferredContactEveryDays: Int? = null,
    val contactsLookupKey: String? = null,
    val importBatchId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false,
    val specialDaysJson: String? = null,
    val privateGiftIdeasJson: String? = null,
    val contactHistoryJson: String? = null,
)
