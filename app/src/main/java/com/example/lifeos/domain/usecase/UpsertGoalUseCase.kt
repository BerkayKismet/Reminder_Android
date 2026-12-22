package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalProgressEntry
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.GoalStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import java.time.LocalDate
import javax.inject.Inject

data class UpsertGoalParams(
    val existingId: Long = 0,
    val title: String,
    val categoryId: Long,
    val projectId: Long? = null,
    val linkedHabitId: Long? = null,
    val metricTarget: Int = 0,
    val metricUnit: String? = null,
    val currentValue: Int = 0,
    val period: GoalPeriod = GoalPeriod.MONTHLY,
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val notes: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val progressHistory: List<GoalProgressEntry> = emptyList(),
    val expected: Goal? = null,
)

class UpsertGoalUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(params: UpsertGoalParams): Goal {
        val title = params.title.trim()
        require(title.isNotEmpty()) { "Hedef başlığı boş olamaz" }
        require(params.categoryId > 0L) { "Yaşam alanı gerekli" }
        require(params.metricTarget >= 0) { "Hedef metrik negatif olamaz" }
        require(params.currentValue >= 0) { "İlerleme negatif olamaz" }
        params.endDate?.let { end ->
            require(!end.isBefore(params.startDate)) { "Bitiş tarihi başlangıçtan önce olamaz" }
        }

        require(params.progressHistory.distinctBy { it.date }.size == params.progressHistory.size)
        val projectId = params.projectId?.takeIf { it > 0L }
        if (projectId != null) {
            val project = projectRepository.getProjectById(projectId)
            require(project != null) { "Bağlı proje bulunamadı" }
            require(project.categoryId == params.categoryId) {
                "Proje ile hedef aynı yaşam alanında olmalı"
            }
        }

        val habitId = params.linkedHabitId?.takeIf { it > 0L }
        if (habitId != null) {
            val habit = taskRepository.getTaskById(habitId)
            require(habit != null && habit.kind == LifeItemKind.HABIT) {
                "Bağlı öğe bir alışkanlık olmalı"
            }
        }

        val draft = Goal(
            id = params.existingId,
            title = title,
            categoryId = params.categoryId,
            projectId = projectId,
            linkedHabitId = habitId,
            metricTarget = params.metricTarget,
            metricUnit = params.metricUnit?.trim()?.takeIf { it.isNotEmpty() },
            currentValue = params.currentValue,
            period = params.period,
            startDate = params.startDate,
            endDate = params.endDate,
            status = params.status,
            notes = params.notes?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = params.createdAt,
            isArchived = params.isArchived,
            progressHistory = params.progressHistory.sortedBy { it.date },
        )
        return if (params.existingId == 0L) {
            val id = goalRepository.insertGoal(draft)
            draft.copy(id = id)
        } else {
            goalRepository.updateGoal(draft, params.expected)
            draft
        }
    }
}
