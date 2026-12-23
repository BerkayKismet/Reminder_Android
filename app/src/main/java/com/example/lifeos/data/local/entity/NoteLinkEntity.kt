package com.example.lifeos.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "note_links",
    primaryKeys = ["noteId", "kind", "targetId", "subtaskId"],
    foreignKeys = [ForeignKey(
        entity = TaskEntity::class,
        parentColumns = ["id"],
        childColumns = ["noteId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class NoteLinkEntity(
    val noteId: Long,
    val kind: String,
    val targetId: Long,
    val subtaskId: String,
)
