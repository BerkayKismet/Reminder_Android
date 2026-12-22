package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.DayRecoveryPlanner
import com.example.lifeos.domain.DayRecoveryPreview
import com.example.lifeos.domain.WeeklyDistribution
import com.example.lifeos.domain.WeeklyDistributionPlanner
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.WeeklyDistributionRepository
import com.example.lifeos.domain.repository.TodayFocusRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import javax.inject.Inject

class RoomWeeklyDistributionRepository @Inject constructor(
    private val database: TaskDatabase,
    private val preferences: UserPreferencesRepository,
    private val todayFocus: TodayFocusRepository,
) : WeeklyDistributionRepository {
    override suspend fun apply(preview: WeeklyDistribution): List<Task>? = database.withTransaction {
        val dao = database.taskDao()
        val current = dao.getAllTasks().map { it.toDomain() }
        val availability = preferences.preferencesFlow.first().workAvailability
        val updates = WeeklyDistributionPlanner.confirmedUpdates(current, preview, LocalDateTime.now(), availability)
            ?: return@withTransaction null
        for (task in updates) dao.updateTask(task.toEntity())
        updates
    }

    override suspend fun applyDayRecovery(preview: DayRecoveryPreview): List<Task>? = database.withTransaction {
        val dao = database.taskDao()
        val current = dao.getAllTasks().map { it.toDomain() }
        val pins = todayFocus.observePinnedIds(preview.date).first().toSet()
        val availability = preferences.preferencesFlow.first().workAvailability
        val updates = DayRecoveryPlanner.confirmedUpdates(current, preview, pins, LocalDateTime.now(), availability)
            ?: return@withTransaction null
        for (task in updates) dao.updateTask(task.toEntity())
        updates
    }
}
