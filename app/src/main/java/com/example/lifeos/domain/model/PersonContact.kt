package com.example.lifeos.domain.model

import java.time.LocalDate

data class PersonContact(
    val id: String,
    val date: LocalDate,
    val note: String = "",
)
