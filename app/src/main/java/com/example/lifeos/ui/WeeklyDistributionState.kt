package com.example.lifeos.ui

import com.example.lifeos.domain.WeeklyDistribution

data class WeeklyDistributionState(
    val preview: WeeklyDistribution? = null,
    val busy: Boolean = false,
    val error: Error? = null,
) {
    enum class Error { STALE, RETRY }
}
