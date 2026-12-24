package com.example.lifeos.domain.repository

import com.example.lifeos.domain.device.DeviceAccessSnapshot
import com.example.lifeos.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface DeviceReadinessRepository {
    /** Tam geri yükleme sonrası kullanıcı kapatana kadar doğru kalır. */
    val checkPending: Flow<Boolean>

    fun setCheckPending(pending: Boolean)

    suspend fun accessSnapshot(preferences: UserPreferences): DeviceAccessSnapshot
}
