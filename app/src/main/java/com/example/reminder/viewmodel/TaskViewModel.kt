package com.example.reminder.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.reminder.data.Priority
import com.example.reminder.data.RepeatType
import com.example.reminder.data.Task
import com.example.reminder.data.TaskCategory
import com.example.reminder.data.TaskRepository
import com.example.reminder.notification.NotificationManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModel(
    private val repository: TaskRepository,
    private val context: Context
) : ViewModel() {

    private val notificationManager = NotificationManager(context)

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _showAddTaskDialog = MutableStateFlow(false)
    val showAddTaskDialog: StateFlow<Boolean> = _showAddTaskDialog.asStateFlow()

    private val _taskDates = MutableStateFlow<Set<LocalDate>>(emptySet())
    val taskDates: StateFlow<Set<LocalDate>> = _taskDates.asStateFlow()

    private val _showCategoryDialog = MutableStateFlow(false)
    val showCategoryDialog: StateFlow<Boolean> = _showCategoryDialog.asStateFlow()

    private val _categories = MutableStateFlow<List<TaskCategory>>(emptyList())
    val categories: StateFlow<List<TaskCategory>> = _categories.asStateFlow()

    private val _taskAddedSuccessfully = MutableStateFlow(false)
    val taskAddedSuccessfully: StateFlow<Boolean> = _taskAddedSuccessfully.asStateFlow()

    init {
        loadTaskDates()
        loadCategories()
    }

    private fun loadTaskDates() {
        viewModelScope.launch {
            val currentDate = LocalDate.now()
            val startDate = currentDate.minusMonths(6).withDayOfMonth(1)
            val endDate = currentDate.plusMonths(6).withDayOfMonth(currentDate.plusMonths(6).lengthOfMonth())

            val dates = repository.getTaskDatesInRange(startDate, endDate)
            _taskDates.value = dates
        }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            repository.getAllCategories().collect { categoryList ->
                _categories.value = categoryList
            }
        }
    }

    fun onMonthChanged(yearMonth: YearMonth) {
        viewModelScope.launch {
            val startDate = yearMonth.atDay(1).minusMonths(1)
            val endDate = yearMonth.atEndOfMonth().plusMonths(1)

            val dates = repository.getTaskDatesInRange(startDate, endDate)
            _taskDates.value = dates
        }
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        viewModelScope.launch {
            repository.generateRepeatingTasks(date)
            loadTaskDates()
        }
    }

    fun getTasksForSelectedDate(): Flow<List<Task>> {
        return _selectedDate.flatMapLatest { date ->
            repository.getTasksByDate(date)
        }
    }

    fun getAllTasks(): Flow<List<Task>> = repository.getAllTasks()

    fun addTask(
        taskItem: String,
        isRepeating: Boolean,
        repeatInterval: Int,
        repeatType: RepeatType,
        notificationTime: LocalTime,
        hasNotification: Boolean,
        categoryId: Long,
        priority: Priority
    ) {
        viewModelScope.launch {
            val task = Task(
                taskItem = taskItem,
                date = _selectedDate.value,
                isRepeating = isRepeating,
                repeatInterval = repeatInterval,
                repeatType = repeatType,
                notificationTime = notificationTime,
                hasNotification = hasNotification,
                categoryId = categoryId,
                priority = priority
            )
            val insertedTask = repository.insertTask(task)

            if (hasNotification) {
                if (isRepeating) {
                    notificationManager.scheduleRepeatingNotification(insertedTask, notificationTime)
                } else {
                    notificationManager.scheduleNotification(insertedTask, notificationTime)
                }
            }

            if (isRepeating) {
                repository.generateRepeatingTasksForFuture(insertedTask, _selectedDate.value)
            }

            loadTaskDates()
            _taskAddedSuccessfully.value = true
        }
    }

    fun updateTaskCompletion(taskId: Long, isCompleted: Boolean) {
        viewModelScope.launch {
            repository.updateTaskCompletion(taskId, isCompleted)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            notificationManager.cancelNotification(task.id)
            repository.deleteTask(task)
            loadTaskDates()
        }
    }

    fun deleteTaskCompletely(task: Task) {
        viewModelScope.launch {
            notificationManager.cancelNotification(task.id)
            repository.deleteTaskCompletely(task)
            loadTaskDates()
        }
    }

    fun updateTaskNotification(taskId: Long, hasNotification: Boolean, notificationTime: LocalTime) {
        viewModelScope.launch {
            repository.updateTaskNotification(taskId, hasNotification, notificationTime)

            if (hasNotification) {
                val task = repository.getTaskById(taskId)
                task?.let {
                    if (it.isRepeating) {
                        notificationManager.scheduleRepeatingNotification(it, notificationTime)
                    } else {
                        notificationManager.scheduleNotification(it, notificationTime)
                    }
                }
            } else {
                notificationManager.cancelNotification(taskId)
            }
        }
    }

    fun showCategoryDialog() {
        _showCategoryDialog.value = true
    }

    fun hideCategoryDialog() {
        _showCategoryDialog.value = false
    }

    fun addCategory(name: String, color: Long, icon: String = "📋") {
        viewModelScope.launch {
            val category = TaskCategory(name = name, color = color, icon = icon)
            repository.insertCategory(category)
        }
    }

    fun updateCategory(category: TaskCategory) {
        viewModelScope.launch {
            repository.updateCategory(category)
        }
    }

    fun deleteCategory(category: TaskCategory) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    fun getCategoriesSync(): List<TaskCategory> {
        return _categories.value
    }

    fun showAddTaskDialog() {
        _showAddTaskDialog.value = true
    }

    fun hideAddTaskDialog() {
        _showAddTaskDialog.value = false
    }

    fun resetTaskAddedSuccess() {
        _taskAddedSuccessfully.value = false
    }

    fun refreshData() {
        viewModelScope.launch {
            loadTaskDates()
            loadCategories()
            repository.generateRepeatingTasks(_selectedDate.value)
        }
    }
}

class TaskViewModelFactory(
    private val repository: TaskRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TaskViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
