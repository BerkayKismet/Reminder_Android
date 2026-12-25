package com.example.lifeos.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
    val today = LocalDate.now()
    // Alanı açmak yalnız bu ekranı etkiler; Plan'ın kategori filtresine dokunmaz.
    var expandedAreaIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }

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
                text = stringResource(R.string.tab_life_areas),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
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
                val selected = area.id in expandedAreaIds
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                        )
                        .clickable {
                            expandedAreaIds = if (selected) expandedAreaIds - area.id else expandedAreaIds + area.id
                        }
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
                            if (selected) {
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
                    }
                }
                if (selected) {
                    AreaItems(
                        goals = areaGoals,
                        items = (openTasks + habits).filter { it.categoryId == area.id },
                        goalProgress = { goal ->
                            GoalProgressCalculator.progress(
                                goal = goal,
                                habitCompletions = habitCompletions,
                                projectTasks = tasks,
                                today = today,
                            ).takeIf { it.denominator > 0 }?.ratio
                        },
                        onOpenGoals = onOpenGoals,
                        onTaskClick = onTaskClick,
                    )
                }
            }
        }
    }
}

/** Seçili alanın içeriği kendi kartının hemen altında açılır. */
@Composable
private fun AreaItems(
    goals: List<Goal>,
    items: List<Task>,
    goalProgress: (Goal) -> Float?,
    onOpenGoals: () -> Unit,
    onTaskClick: (Task) -> Unit,
) {
    Column(modifier = Modifier.padding(start = 16.dp)) {
        if (goals.isEmpty() && items.isEmpty()) {
            Text(
                text = stringResource(R.string.no_tasks_for_category),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        goals.forEach { goal ->
            AreaItemRow(
                title = goal.title,
                kind = stringResource(R.string.life_area_goal_label),
                progress = goalProgress(goal),
                onClick = onOpenGoals,
            )
        }
        items.forEach { task ->
            AreaItemRow(task.title, stringResource(task.kind.labelRes)) { onTaskClick(task) }
        }
    }
}

@Composable
private fun AreaItemRow(title: String, kind: String, progress: Float? = null, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = kind,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        progress?.let { ratio ->
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            )
        }
    }
}

@get:StringRes
private val LifeItemKind.labelRes: Int
    get() = when (this) {
        LifeItemKind.TASK -> R.string.kind_task
        LifeItemKind.HABIT -> R.string.kind_habit
        LifeItemKind.EVENT -> R.string.kind_event
        LifeItemKind.NOTE -> R.string.kind_note
        LifeItemKind.REMINDER -> R.string.kind_reminder
    }
