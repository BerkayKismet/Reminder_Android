package com.example.lifeos.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lifeos.R
import com.example.lifeos.ui.components.EmptyState
import com.example.lifeos.domain.GoalProgress
import com.example.lifeos.domain.GoalProgressCalculator
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.GoalStatus
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task

@Composable
fun GoalsScreen(
    goals: List<Goal>,
    categories: List<Category>,
    projects: List<Project>,
    habits: List<Task>,
    activeTasks: List<Task>,
    onBack: () -> Unit,
    onUpsertGoal: (Goal) -> Unit,
    onArchiveGoal: (Long) -> Unit,
    modifier: Modifier = Modifier,
    habitCompletions: List<HabitCompletion> = emptyList(),
) {
    var editing by remember { mutableStateOf<Goal?>(null) }
    var isAdding by remember { mutableStateOf(value = false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.goals_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { isAdding = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.add_goal_cd),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        if (goals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(R.string.goals_empty),
                    subtitle = stringResource(R.string.goals_empty_hint),
                    icon = Icons.Outlined.Flag,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(goals, key = Goal::id) { goal ->
                    val progress = remember(goal, habitCompletions, activeTasks) {
                        GoalProgressCalculator.progress(
                            goal = goal,
                            habitCompletions = habitCompletions,
                            projectTasks = activeTasks,
                        )
                    }
                    GoalRow(
                        goal = goal,
                        categoryName = categories.find { it.id == goal.categoryId }?.name,
                        progress = progress,
                        onEdit = { editing = goal },
                    ) { onArchiveGoal(goal.id) }
                }
            }
        }
    }

    if (isAdding || (editing != null)) {
        GoalEditorDialog(
            initial = editing,
            categories = categories,
            projects = projects,
            habits = habits.filter { it.kind == LifeItemKind.HABIT && !it.isArchived },
            onDismiss = {
                isAdding = false
                editing = null
            },
        ) { goal ->
            onUpsertGoal(goal)
            isAdding = false
            editing = null
        }
    }
}

@Composable
private fun GoalRow(
    goal: Goal,
    categoryName: String?,
    progress: GoalProgress,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val subtitle = buildString {
                        categoryName?.let { append(it) }
                        if (isNotEmpty()) append(" · ")
                        append(goalStatusLabel(goal.status))
                        append(" · ")
                        append(goalPeriodLabel(goal.period))
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.edit_goal_cd),
                    )
                }
                IconButton(onClick = onArchive) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = stringResource(R.string.goal_archive),
                    )
                }
            }
            if (progress.denominator > 0) {
                LinearProgressIndicator(
                    progress = { progress.ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                )
                Text(
                    text = stringResource(
                        R.string.goal_progress_label,
                        progress.numerator,
                        progress.denominator,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = stringResource(R.string.goal_progress_untracked),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GoalEditorDialog(
    initial: Goal?,
    categories: List<Category>,
    projects: List<Project>,
    habits: List<Task>,
    onDismiss: () -> Unit,
    onConfirm: (Goal) -> Unit,
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var status by remember(initial?.id) {
        mutableStateOf(initial?.status ?: GoalStatus.ACTIVE)
    }
    var period by remember(initial?.id) {
        mutableStateOf(initial?.period ?: GoalPeriod.MONTHLY)
    }
    var categoryId by remember(initial?.id) {
        mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id)
    }
    var projectId by remember(initial?.id) {
        mutableStateOf(initial?.projectId)
    }
    var linkedHabitId by remember(initial?.id) {
        mutableStateOf(initial?.linkedHabitId)
    }
    var metricTarget by remember(initial?.id) {
        mutableIntStateOf(initial?.metricTarget ?: 0)
    }
    var metricUnit by remember(initial?.id) {
        mutableStateOf(initial?.metricUnit.orEmpty())
    }
    var currentValue by remember(initial?.id) {
        mutableIntStateOf(initial?.currentValue ?: 0)
    }

    val areaProjects = projects.filter { !it.isArchived && (it.categoryId == categoryId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.add_goal_title else R.string.edit_goal_title,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.goal_title_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.goal_notes_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.goal_status_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GoalStatus.entries) { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(goalStatusLabel(option)) },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.goal_period_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GoalPeriod.entries) { option ->
                        FilterChip(
                            selected = period == option,
                            onClick = { period = option },
                            label = { Text(goalPeriodLabel(option)) },
                        )
                    }
                }
                if (categories.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.goal_area_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = Category::id) { category ->
                            FilterChip(
                                selected = categoryId == category.id,
                                onClick = {
                                    categoryId = category.id
                                    if ((projectId != null) &&
                                        projects.none {
                                            (it.id == projectId) && (it.categoryId == category.id)
                                        }
                                    ) {
                                        projectId = null
                                    }
                                },
                                label = { Text(category.name) },
                            )
                        }
                    }
                }
                if (areaProjects.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.goal_project_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = projectId == null,
                                onClick = { projectId = null },
                                label = { Text(stringResource(R.string.goal_link_none)) },
                            )
                        }
                        items(areaProjects, key = Project::id) { project ->
                            FilterChip(
                                selected = projectId == project.id,
                                onClick = { projectId = project.id },
                                label = { Text(project.title) },
                            )
                        }
                    }
                }
                if (habits.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.goal_habit_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = linkedHabitId == null,
                                onClick = { linkedHabitId = null },
                                label = { Text(stringResource(R.string.goal_link_none)) },
                            )
                        }
                        items(habits, key = Task::id) { habit ->
                            FilterChip(
                                selected = linkedHabitId == habit.id,
                                onClick = { linkedHabitId = habit.id },
                                label = { Text(habit.title) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = if (metricTarget == 0) "" else metricTarget.toString(),
                    onValueChange = { raw ->
                        metricTarget = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                    },
                    label = { Text(stringResource(R.string.goal_metric_target_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = metricUnit,
                    onValueChange = { metricUnit = it },
                    label = { Text(stringResource(R.string.goal_metric_unit_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if ((linkedHabitId == null) && (projectId == null)) {
                    OutlinedTextField(
                        value = if (currentValue == 0) "" else currentValue.toString(),
                        onValueChange = { raw ->
                            currentValue = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                        },
                        label = { Text(stringResource(R.string.goal_current_value_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedCategory = categoryId ?: return@Button
                    if (title.isBlank()) return@Button
                    onConfirm(
                        Goal(
                            id = initial?.id ?: 0L,
                            title = title.trim(),
                            categoryId = resolvedCategory,
                            projectId = projectId,
                            linkedHabitId = linkedHabitId,
                            metricTarget = metricTarget,
                            metricUnit = metricUnit.trim().takeIf { it.isNotEmpty() },
                            currentValue = currentValue,
                            period = period,
                            startDate = initial?.startDate ?: java.time.LocalDate.now(),
                            endDate = initial?.endDate,
                            status = status,
                            notes = notes.trim().takeIf { it.isNotEmpty() },
                            createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                            isArchived = initial?.isArchived == true,
                        ),
                    )
                },
                enabled = title.isNotBlank() && (categoryId != null),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun goalStatusLabel(status: GoalStatus): String = stringResource(
    when (status) {
        GoalStatus.ACTIVE -> R.string.goal_status_active
        GoalStatus.PAUSED -> R.string.goal_status_paused
        GoalStatus.ACHIEVED -> R.string.goal_status_achieved
        GoalStatus.ABANDONED -> R.string.goal_status_abandoned
    },
)

@Composable
private fun goalPeriodLabel(period: GoalPeriod): String = stringResource(
    when (period) {
        GoalPeriod.WEEKLY -> R.string.goal_period_weekly
        GoalPeriod.MONTHLY -> R.string.goal_period_monthly
        GoalPeriod.QUARTERLY -> R.string.goal_period_quarterly
        GoalPeriod.YEARLY -> R.string.goal_period_yearly
        GoalPeriod.CUSTOM -> R.string.goal_period_custom
    },
)
