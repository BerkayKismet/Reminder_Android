package com.example.lifeos.data.repository

import androidx.room.withTransaction
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.WeeklyDistribution
import com.example.lifeos.domain.WeeklyDistributionPlanner
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.WeeklyDistributionRepository
import java.time.LocalDateTime
import javax.inject.Inject

class RoomWeeklyDistributionRepository @Inject constructor(
    private val database: TaskDatabase,
) : WeeklyDistributionRepository {
    override suspend fun apply(preview: WeeklyDistribution): List<Task>? = database.withTransaction {
        val dao = database.taskDao()
        val current = dao.getAllTasks().map { it.toDomain() }
        val updates = WeeklyDistributionPlanner.confirmedUpdates(current, preview, LocalDateTime.now())
            ?: return@withTransaction null
        for (task in updates) dao.updateTask(task.toEntity())
        updates
    }
}
