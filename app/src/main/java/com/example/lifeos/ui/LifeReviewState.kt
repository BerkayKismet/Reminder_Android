package com.example.lifeos.ui

import com.example.lifeos.domain.LifeReview
import com.example.lifeos.domain.WeeklyGoalPlan

data class LifeReviewState(
    val review: LifeReview? = null,
    val reviewedKeys: Set<String> = emptySet(),
    val isReviewing: Boolean = false,
    val busy: Boolean = false,
    val saveFailed: Boolean = false,
    val goalPlans: List<WeeklyGoalPlan> = emptyList(),
    val sessionGoalId: Long? = null,
    val sessionSaveFailed: Boolean = false,
)
