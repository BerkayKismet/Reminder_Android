package com.example.lifeos.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "personal_routines")
data class PersonalRoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val payload: String,
)
