package com.example.lifeos.domain.repository

import com.example.lifeos.domain.WeeklyDistribution
import com.example.lifeos.domain.model.Task

interface WeeklyDistributionRepository {
    /** Returns null when the preview is stale. All moves are committed together. */
    suspend fun apply(preview: WeeklyDistribution): List<Task>?
}
