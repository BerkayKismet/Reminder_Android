package com.example.lifeos.domain.health

import java.time.LocalDate

/**
 * Health Connect okuma adaptörü. Opt-in kapalıyken use case çağırmamalı.
 */
interface HealthConnectGateway {
    fun isAvailable(): Boolean
    suspend fun hasReadPermission(): Boolean
    /** Bugünün adım sayısı; izin yoksa null. */
    suspend fun readSteps(date: LocalDate): Long?
}
