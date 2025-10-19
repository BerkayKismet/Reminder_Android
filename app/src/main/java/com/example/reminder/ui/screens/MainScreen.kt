package com.example.reminder.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reminder.data.TaskDatabase
import com.example.reminder.data.TaskRepository
import com.example.reminder.ui.components.AddTaskDialog
import com.example.reminder.ui.components.CalendarView
import com.example.reminder.ui.components.CategoryFilterRow
import com.example.reminder.ui.components.TaskList
import com.example.reminder.viewmodel.TaskViewModel
import com.example.reminder.viewmodel.TaskViewModelFactory
import androidx.compose.ui.unit.sp
import com.example.reminder.data.Priority
import com.example.reminder.data.TaskCategory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val database = TaskDatabase.getDatabase(context)
    val repository = TaskRepository(database.taskDao(), database.categoryDao())
    val viewModel: TaskViewModel = viewModel(
        factory = TaskViewModelFactory(repository, context)
    )

    val selectedDate by viewModel.selectedDate.collectAsState()
    val showAddTaskDialog by viewModel.showAddTaskDialog.collectAsState()
    val tasksForDate by viewModel.getTasksForSelectedDate().collectAsState(initial = emptyList())
    val taskDates by viewModel.taskDates.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val showCategoryDialog by viewModel.showCategoryDialog.collectAsState()
    val taskAddedSuccessfully by viewModel.taskAddedSuccessfully.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    var selectedCategoryFilter by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedPriorityFilter by remember { mutableStateOf<Set<Priority>>(emptySet()) }

    val filteredTasks = remember(tasksForDate, selectedCategoryFilter, selectedPriorityFilter) {
        var filtered = tasksForDate

        if (selectedCategoryFilter.isNotEmpty()) {
            filtered = filtered.filter { task -> selectedCategoryFilter.contains(task.categoryId) }
        }

        if (selectedPriorityFilter.isNotEmpty()) {
            filtered = filtered.filter { task -> selectedPriorityFilter.contains(task.priority) }
        }

        filtered
    }

    var showDropdownMenu by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        CategoryFilterRow(
                            categories = categories,
                            selectedCategories = selectedCategoryFilter,
                            onCategoryToggled = { categoryId ->
                                selectedCategoryFilter = if (selectedCategoryFilter.contains(categoryId)) {
                                    selectedCategoryFilter - categoryId
                                } else {
                                    selectedCategoryFilter + categoryId
                                }
                            },
                            onClearFilter = { selectedCategoryFilter = emptySet() },
                            modifier = Modifier.padding(vertical = 2.dp),
                            onSelectAll = { selectedCategoryFilter = emptySet() } // Add this line
                        )

                        PriorityFilterRow(
                            selectedPriorities = selectedPriorityFilter,
                            onPriorityToggled = { priority ->
                                selectedPriorityFilter = if (selectedPriorityFilter.contains(priority)) {
                                    selectedPriorityFilter - priority
                                } else {
                                    selectedPriorityFilter + priority
                                }
                            },
                            onClearFilter = { selectedPriorityFilter = emptySet() },
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showDropdownMenu = true }) {
                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = showDropdownMenu,
                        onDismissRequest = { showDropdownMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Manage Categories") },
                            onClick = {
                                showDropdownMenu = false
                                viewModel.showCategoryDialog()
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.showAddTaskDialog() },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Task")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                    focusManager.clearFocus()
                },
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CalendarView(
                    selectedDate = selectedDate,
                    onDateSelected = { date -> viewModel.selectDate(date) },
                    taskDates = taskDates,
                    onMonthChanged = { yearMonth -> viewModel.onMonthChanged(yearMonth) },
                    modifier = Modifier.padding(16.dp)
                )
            }

            item {
                TaskList(
                    tasks = filteredTasks,
                    onTaskCompleted = { taskId, isCompleted -> viewModel.updateTaskCompletion(taskId, isCompleted) },
                    onTaskDeleted = { task -> viewModel.deleteTask(task) },
                    onTaskDeletedCompletely = { task -> viewModel.deleteTaskCompletely(task) },
                    categories = categories,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
            }
        }

        if (showAddTaskDialog) {
            AddTaskDialog(
                onDismiss = { viewModel.hideAddTaskDialog() },
                onAddTask = { taskItem, isRepeating, repeatInterval, repeatType, notificationTime, hasNotification, categoryId, priority ->
                    viewModel.addTask(taskItem, isRepeating, repeatInterval, repeatType, notificationTime, hasNotification, categoryId, priority)
                    viewModel.hideAddTaskDialog()
                },
                categories = categories,
                onManageCategories = {
                    viewModel.hideAddTaskDialog()
                    viewModel.showCategoryDialog()
                }
            )
        }

        if (showCategoryDialog) {
            com.example.reminder.ui.components.CategoryManagementDialog(
                categories = categories,
                onDismiss = { viewModel.hideCategoryDialog() },
                onAddCategory = { name, color, icon -> viewModel.addCategory(name, color, icon) },
                onEditCategory = { category -> viewModel.updateCategory(category) },
                onDeleteCategory = { category -> viewModel.deleteCategory(category) }
            )
        }
    }

    LaunchedEffect(taskAddedSuccessfully) {
        if (taskAddedSuccessfully) {
            snackbarHostState.showSnackbar("Task added successfully!")
            viewModel.resetTaskAddedSuccess()
        }
    }
}

@Composable
fun PriorityFilterRow(
    selectedPriorities: Set<Priority>,
    onPriorityToggled: (Priority) -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Priority:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Priority.values().forEach { priority ->
            FilterChip(
                onClick = { onPriorityToggled(priority) },
                label = { Text(text = priority.name, fontSize = 11.sp) },
                selected = selectedPriorities.contains(priority),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }

        if (selectedPriorities.isNotEmpty()) {
            TextButton(onClick = onClearFilter, modifier = Modifier.padding(start = 8.dp)) {
                Text(text = "Clear", fontSize = 11.sp)
            }
        }
    }
}
