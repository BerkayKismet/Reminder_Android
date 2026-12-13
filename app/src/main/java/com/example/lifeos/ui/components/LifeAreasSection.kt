package com.example.lifeos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.domain.GoalProgressCalculator
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import java.time.LocalDate

@Composable
fun LifeAreasSection(
    categories: List<Category>,
    tasks: List<Task>,
    selectedAreaIds: Set<Long>,
    onAreaClick: (Long) -> Unit,
    onClearFilter: () -> Unit,
    onManageAreas: () -> Unit,
    onTaskClick: (Task) -> Unit,
    modifier: Modifier = Modifier,
    projects: List<Project> = emptyList(),
    goals: List<Goal> = emptyList(),
    habitCompletions: List<HabitCompletion> = emptyList(),
    onOpenGoals: () -> Unit = {},
) {
    val openTasks = tasks.filter {
        !it.isArchived && !it.isCompleted && it.kind != LifeItemKind.HABIT
    }
    val habits = tasks.filter { !it.isArchived && it.kind == LifeItemKind.HABIT }
    val today = remember { LocalDate.now() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.life_areas_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            TextButton(onClick = onManageAreas) {
                Text(stringResource(R.string.manage_life_areas))
            }
        }

        if (categories.isEmpty()) {
            Text(
                text = stringResource(R.string.no_categories),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.life_areas_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            categories.forEach { area ->
                val taskCount = openTasks.count { it.categoryId == area.id }
                val habitCount = habits.count { it.categoryId == area.id }
                val openProjectCount = remember(projects, area.id) {
                    GoalProgressCalculator.openProjectsForArea(area.id, projects)
                }
                val areaGoals = goals.filter { it.categoryId == area.id && !it.isArchived }
                val weeklyMinutes = remember(tasks, area.id, today) {
                    GoalProgressCalculator.weeklyLoadMinutes(area.id, tasks, today)
                }
                val selected = selectedAreaIds.contains(area.id)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                        )
                        .clickable { onAreaClick(area.id) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (area.color != 0L) {
                                        Color(area.color.toInt())
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = area.icon)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = area.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = stringResource(
                                    R.string.life_area_counts,
                                    taskCount,
                                    habitCount,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(
                                    R.string.life_area_dashboard,
                                    openProjectCount,
                                    areaGoals.size,
                                    weeklyMinutes,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    areaGoals.take(2).forEach { goal ->
                        val progress = remember(goal, habitCompletions, tasks) {
                            GoalProgressCalculator.progress(
                                goal = goal,
                                habitCompletions = habitCompletions,
                                projectTasks = tasks,
                                today = today,
                            )
                        }
                        if (progress.denominator > 0) {
                            LinearProgressIndicator(
                                progress = { progress.ratio },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        TextButton(onClick = onOpenGoals) {
            Text(stringResource(R.string.goals_menu))
        }

        if (selectedAreaIds.isNotEmpty()) {
            TextButton(onClick = onClearFilter) {
                Text(stringResource(R.string.clear_filter))
            }
            val filtered = (openTasks + habits).filter { it.categoryId in selectedAreaIds }
            val filteredGoals = goals.filter { it.categoryId in selectedAreaIds && !it.isArchived }
            if (filtered.isEmpty() && filteredGoals.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_tasks_for_category),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.life_area_goals_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                filteredGoals.forEach { goal ->
                    Text(
                        text = goal.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenGoals)
                            .padding(vertical = 8.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                filtered.forEach { task ->
                    Text(
                        text = "${task.title} · ${task.kind.name.lowercase()}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTaskClick(task) }
                            .padding(vertical = 8.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}
