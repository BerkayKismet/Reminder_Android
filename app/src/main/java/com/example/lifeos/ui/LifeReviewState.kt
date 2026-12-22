package com.example.lifeos.ui

import com.example.lifeos.domain.LifeReview

data class LifeReviewState(
    val review: LifeReview? = null,
    val reviewedKeys: Set<String> = emptySet(),
    val isReviewing: Boolean = false,
    val busy: Boolean = false,
    val saveFailed: Boolean = false,
)
