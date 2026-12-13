package com.example.lifeos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.LifeReview

@Composable
fun LifeReviewDialog(
    review: LifeReview,
    onDismiss: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    val lastStep = 3

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    when (step) {
                        0 -> R.string.life_review_step_insight
                        1 -> R.string.life_review_step_gtd
                        2 -> R.string.life_review_step_projects
                        else -> R.string.life_review_step_blocked
                    },
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (step) {
                    0 -> {
                        Text(
                            text = stringResource(
                                R.string.weekly_insight_body,
                                review.insight.completedCount,
                                review.insight.openCount,
                                review.insight.overdueCount,
                                review.insight.habitStreakDays,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    1 -> {
                        Text(
                            text = stringResource(
                                R.string.life_review_gtd_body,
                                review.inboxCount,
                                review.waitingCount,
                                review.somedayCount,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        review.overdueTasks.take(5).forEach { task ->
                            Text(
                                text = "• ${task.title}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                    2 -> {
                        Text(
                            text = stringResource(
                                R.string.life_review_projects_body,
                                review.activeProjectCount,
                                review.stalledProjects.size,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        review.stalledProjects.forEach { project ->
                            Text(
                                text = "• ${project.title}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                    else -> {
                        if (review.blockedOpenTasks.isEmpty()) {
                            Text(
                                text = stringResource(R.string.life_review_blocked_empty),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.life_review_blocked_body),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            review.blockedOpenTasks.forEach { task ->
                                Text(
                                    text = "• ${task.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(start = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (step >= lastStep) onDismiss() else step += 1
                },
            ) {
                Text(
                    stringResource(
                        if (step >= lastStep) R.string.life_review_done else R.string.life_review_next,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
