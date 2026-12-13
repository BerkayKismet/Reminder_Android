package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.health.HealthConnectGateway
import com.example.lifeos.domain.model.HealthHabitContext
import com.example.lifeos.domain.repository.UserPreferencesRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Health Connect opt-in habit bağlamı. Kapalıyken gateway okuması yok.
 */
class GetHealthHabitContextUseCase @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val gateway: HealthConnectGateway,
) {
    suspend operator fun invoke(today: LocalDate = LocalDate.now()): HealthHabitContext {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!prefs.healthConnectEnabled) {
            return HealthHabitContext(enabled = false)
        }
        if (!gateway.isAvailable()) {
            return HealthHabitContext(enabled = true, permissionNeeded = true)
        }
        if (!gateway.hasReadPermission()) {
            return HealthHabitContext(enabled = true, permissionNeeded = true)
        }
        return HealthHabitContext(
            enabled = true,
            stepsToday = gateway.readSteps(today),
            permissionNeeded = false,
        )
    }
}
