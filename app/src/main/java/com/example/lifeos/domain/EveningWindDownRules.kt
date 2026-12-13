package com.example.lifeos.domain

import java.time.LocalDate
import java.time.LocalTime

/**
 * Akşam kapanışı kartı / sheet görünürlük kuralları (30 sn ritüel).
 */
object EveningWindDownRules {
    val START_TIME: LocalTime = LocalTime.of(18, 0)

    fun shouldOffer(
        hasOpenWork: Boolean,
        dismissedEpochDay: Long?,
        today: LocalDate = LocalDate.now(),
        now: LocalTime = LocalTime.now(),
    ): Boolean {
        return hasOpenWork &&
            !now.isBefore(START_TIME) &&
            (dismissedEpochDay != today.toEpochDay())
    }
}
