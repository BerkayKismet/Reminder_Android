package com.example.lifeos.domain.model

import java.time.LocalDate

data class GoalProgressEntry(val date: LocalDate, val amount: Int) {
    init {
        require(amount > 0)
    }
}
