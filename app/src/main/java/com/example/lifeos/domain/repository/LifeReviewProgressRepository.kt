package com.example.lifeos.domain.repository

interface LifeReviewProgressRepository {
    suspend fun reviewedKeys(): Set<String>
    suspend fun markReviewed(key: String)
    suspend fun clear()
}
