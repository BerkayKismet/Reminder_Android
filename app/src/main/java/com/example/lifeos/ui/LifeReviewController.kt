package com.example.lifeos.ui

import com.example.lifeos.domain.LifeReviewComposer
import com.example.lifeos.domain.LifeReviewItem
import com.example.lifeos.domain.repository.LifeReviewProgressRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.usecase.GetWeeklyInsightUseCase
import com.example.lifeos.domain.usecase.WeeklyGoalPlanningUseCase
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Yaşam gözden geçirmesi: rapor ve sıradaki kayıtlar. */
internal class LifeReviewController(
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val progressRepository: LifeReviewProgressRepository,
    private val getWeeklyInsight: GetWeeklyInsightUseCase,
    private val weeklyGoalPlanning: WeeklyGoalPlanningUseCase,
    private val scope: CoroutineScope,
    private val openItemEditor: suspend (LifeReviewItem) -> Unit,
    private val showUserMessage: (TaskUserMessage) -> Unit,
) {
    private val mutableState = MutableStateFlow(LifeReviewState())
    val state: StateFlow<LifeReviewState> = mutableState.asStateFlow()

    fun openLifeReview() {
        if (state.value.busy) return
        updateLifeReview { copy(busy = true, saveFailed = false) }
        scope.launch {
            try {
                val now = LocalDateTime.now()
                val today = now.toLocalDate()
                val insight = getWeeklyInsight(today)
                val tasks = taskRepository.getAllTasks()
                val projects = projectRepository.getAllProjects()
                val review = LifeReviewComposer.compose(insight, tasks, projects, today)
                val goalPlans = weeklyGoalPlanning(projects, tasks, now)
                val reviewedKeys = progressRepository.reviewedKeys()
                updateLifeReview {
                    copy(
                        review = review,
                        reviewedKeys = reviewedKeys,
                        goalPlans = goalPlans,
                        isReviewing = isReviewing || reviewedKeys.isNotEmpty(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                showUserMessage(TaskUserMessage.LifeReviewLoadFailed)
            } finally {
                updateLifeReview { copy(busy = false) }
            }
        }
    }

    fun closeLifeReview() = updateLifeReview {
        if (busy) this else copy(review = null, saveFailed = false)
    }

    fun setReviewing(reviewing: Boolean) = updateLifeReview { copy(isReviewing = reviewing) }

    fun editLifeReviewItem() {
        val current = state.value
        if (current.busy) return
        val item = current.review?.nextItem(current.reviewedKeys) ?: return
        updateLifeReview { copy(busy = true, saveFailed = false) }
        scope.launch {
            try {
                openItemEditor(item)
                updateLifeReview { copy(review = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                updateLifeReview { copy(saveFailed = true) }
            } finally {
                updateLifeReview { copy(busy = false) }
            }
        }
    }

    fun advanceLifeReview(key: String?) {
        val current = state.value
        val review = current.review ?: return
        if (current.busy || review.nextItem(current.reviewedKeys)?.key != key) return
        updateLifeReview { copy(busy = true, saveFailed = false) }
        scope.launch {
            try {
                if (key == null) {
                    progressRepository.clear()
                    updateLifeReview { LifeReviewState() }
                } else {
                    progressRepository.markReviewed(key)
                    updateLifeReview { copy(reviewedKeys = reviewedKeys + key) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                updateLifeReview { copy(saveFailed = true) }
            } finally {
                updateLifeReview { copy(busy = false) }
            }
        }
    }

    private fun updateLifeReview(transform: LifeReviewState.() -> LifeReviewState) {
        mutableState.update { it.transform() }
    }
}
