package com.example.lifeos.domain.model

import java.time.LocalDate

data class PersonalRoutineStep(val title: String, val minutes: Int) {
    init {
        require(title.isNotBlank() && minutes > 0)
    }
}

enum class RoutineStepOutcome { COMPLETED, SKIPPED }

data class PersonalRoutine(
    val name: String,
    val steps: List<PersonalRoutineStep>,
    val id: Long = 0,
    val progressDate: LocalDate? = null,
    val outcomes: List<RoutineStepOutcome> = emptyList(),
) {
    init {
        require(name.isNotBlank() && steps.isNotEmpty())
        require(outcomes.size <= steps.size && (outcomes.isEmpty() || progressDate != null))
    }

    fun outcomesOn(date: LocalDate): List<RoutineStepOutcome> =
        if (date == progressDate) outcomes else emptyList()

    fun advance(date: LocalDate, outcome: RoutineStepOutcome): PersonalRoutine? {
        val previous = outcomesOn(date)
        if (previous.size == steps.size) return null
        return copy(progressDate = date, outcomes = previous + outcome)
    }
}
