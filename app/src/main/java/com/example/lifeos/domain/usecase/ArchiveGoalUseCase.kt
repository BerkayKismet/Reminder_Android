package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.repository.GoalRepository
import javax.inject.Inject

class ArchiveGoalUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
) {
    suspend operator fun invoke(goalId: Long, archived: Boolean = true) {
        goalRepository.archiveGoal(goalId, archived)
    }
}
