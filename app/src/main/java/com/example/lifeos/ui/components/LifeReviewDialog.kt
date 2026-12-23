package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.LifeReviewItem
import com.example.lifeos.domain.model.Category
import com.example.lifeos.ui.LifeReviewState
import com.example.lifeos.ui.TaskUserAction

@Composable
fun LifeReviewDialog(
    state: LifeReviewState,
    categories: List<Category>,
    onAction: (TaskUserAction) -> Unit,
) {
    val review = state.review ?: return
    val dismiss = { onAction(TaskUserAction.CloseLifeReview) }

    if (!state.isReviewing) {
        LifeReviewReportDialog(
            review = review,
            state = state,
            onAction = onAction,
            categories = categories,
            onStart = { onAction(TaskUserAction.StartLifeReviewQueue) },
            onDismiss = dismiss,
        )
        return
    }

    val item = review.nextItem(state.reviewedKeys)
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.life_review_menu)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (item) {
                    is LifeReviewItem.ProjectWithoutNextStep -> {
                        Text(item.project.title, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.life_review_no_next_step))
                    }
                    is LifeReviewItem.RescheduledTask -> {
                        Text(item.task.title, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.life_review_rescheduled, item.task.rescheduleCount))
                    }
                    null -> Text(stringResource(R.string.life_review_queue_empty))
                }
                if (item != null) {
                    TextButton(
                        onClick = { onAction(TaskUserAction.EditLifeReviewItem) },
                        enabled = !state.busy,
                    ) {
                        Text(stringResource(
                            if (item is LifeReviewItem.ProjectWithoutNextStep) {
                                R.string.life_review_add_next_step
                            } else {
                                R.string.life_review_edit_task
                            },
                        ))
                    }
                }
                if (state.saveFailed) {
                    Text(
                        stringResource(R.string.life_review_save_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAction(
                        if (item == null) TaskUserAction.FinishLifeReview
                        else TaskUserAction.AdvanceLifeReview(item.key),
                    )
                },
                enabled = !state.busy,
            ) {
                Text(stringResource(if (item == null) R.string.life_review_done else R.string.life_review_next))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onAction(TaskUserAction.ShowLifeReviewReport) },
                enabled = !state.busy,
            ) {
                Text(stringResource(R.string.life_review_back_to_report))
            }
        },
    )
}
