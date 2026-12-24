package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.device.DeviceReadinessPlanner
import com.example.lifeos.domain.device.DeviceReadinessReport
import com.example.lifeos.domain.repository.DeviceReadinessRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class GetDeviceReadinessUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val deviceRepository: DeviceReadinessRepository,
) {
    suspend operator fun invoke(): DeviceReadinessReport {
        val preferences = preferencesRepository.preferencesFlow.first()
        val tasks = taskRepository.getSchedulableTasks(LocalDate.now().minusDays(2)) +
            taskRepository.getSchedulableContextReminders()
        return DeviceReadinessPlanner.plan(
            tasks = tasks,
            preferences = preferences,
            access = deviceRepository.accessSnapshot(preferences),
            nowMillis = System.currentTimeMillis(),
            zone = ZoneId.systemDefault(),
        )
    }
}
