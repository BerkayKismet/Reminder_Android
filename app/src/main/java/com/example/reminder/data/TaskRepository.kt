package com.example.reminder.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

class TaskRepository(
    private val taskDao: TaskDao,
    private val categoryDao: CategoryDao
) {

    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

    fun getTasksByDate(date: LocalDate): Flow<List<Task>> = taskDao.getTasksByDate(date)

    suspend fun insertTask(task: Task): Task {
        val id = taskDao.insertTask(task)
        return task.copy(id = id)
    }

    suspend fun updateTask(task: Task) = taskDao.updateTask(task)

    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)

    suspend fun deleteTaskCompletely(task: Task) {
        if (task.isRepeating) {
            taskDao.deleteAllRepeatingInstances(task.taskItem, task.repeatType)
        } else {
            taskDao.deleteTask(task)
        }
    }

    suspend fun updateTaskCompletion(id: Long, isCompleted: Boolean) =
        taskDao.updateTaskCompletion(id, isCompleted)

    suspend fun updateTaskNotification(taskId: Long, hasNotification: Boolean, notificationTime: LocalTime) {
        taskDao.updateTaskNotification(taskId, hasNotification, notificationTime)
    }

    suspend fun getTaskById(id: Long): Task? = taskDao.getTaskById(id)

    // Kategori yönetim fonksiyonları
    fun getAllCategories(): Flow<List<TaskCategory>> = categoryDao.getAllCategories()

    suspend fun getAllCategoriesSync(): List<TaskCategory> = categoryDao.getAllCategoriesSync()

    suspend fun insertCategory(category: TaskCategory): Long = categoryDao.insertCategory(category)

    suspend fun updateCategory(category: TaskCategory) = categoryDao.updateCategory(category)

    suspend fun deleteCategory(category: TaskCategory) = categoryDao.deleteCategory(category)

    suspend fun getCategoryById(id: Long): TaskCategory? = categoryDao.getCategoryById(id)

    suspend fun getCategoryByName(name: String): TaskCategory? = categoryDao.getCategoryByName(name)

    suspend fun getTaskDatesInRange(startDate: LocalDate, endDate: LocalDate): Set<LocalDate> {
        return taskDao.getTaskDatesInRange(startDate, endDate).toSet()
    }

    suspend fun generateRepeatingTasks(targetDate: LocalDate) {
        val repeatingTasks = taskDao.getRepeatingTasks()

        for (task in repeatingTasks) {
            val taskDate = task.date

            if (targetDate.isBefore(taskDate)) continue

            val shouldCreateTask = when (task.repeatType) {
                RepeatType.DAILY -> {
                    val daysDifference = ChronoUnit.DAYS.between(taskDate, targetDate)
                    task.repeatInterval > 0 && daysDifference > 0 && daysDifference % task.repeatInterval == 0L
                }
                RepeatType.WEEKLY -> {
                    val daysDifference = ChronoUnit.DAYS.between(taskDate, targetDate)
                    daysDifference > 0 && daysDifference % 7 == 0L && taskDate.dayOfWeek == targetDate.dayOfWeek
                }
                RepeatType.MONTHLY -> {
                    val monthsDifference = ChronoUnit.MONTHS.between(taskDate, targetDate)
                    monthsDifference > 0 && taskDate.dayOfMonth == targetDate.dayOfMonth
                }
                RepeatType.YEARLY -> {
                    val yearsDifference = ChronoUnit.YEARS.between(taskDate, targetDate)
                    yearsDifference > 0 &&
                            taskDate.month == targetDate.month &&
                            taskDate.dayOfMonth == targetDate.dayOfMonth
                }
                RepeatType.CUSTOM -> {
                    val daysDifference = ChronoUnit.DAYS.between(taskDate, targetDate)
                    task.repeatInterval > 0 && daysDifference > 0 && daysDifference % task.repeatInterval == 0L
                }
                else -> false
            }

            if (shouldCreateTask) {
                val existingTasks = taskDao.getTasksByDateSync(targetDate)
                val hasExisting = existingTasks.any {
                    it.taskItem == task.taskItem &&
                            it.isRepeating == task.isRepeating &&
                            it.repeatType == task.repeatType
                }

                if (!hasExisting) {
                    val newTask = task.copy(
                        id = 0,
                        date = targetDate,
                        isCompleted = false,
                        createdAt = System.currentTimeMillis()
                    )
                    insertTask(newTask)
                }
            }
        }
    }

    suspend fun generateRepeatingTasksForFuture(task: Task, startDate: LocalDate) {
        val currentDate = LocalDate.now()
        val endDate = currentDate.plusMonths(6)

        var targetDate = startDate
        var iterationCount = 0
        val maxIterations = 365

        while (targetDate.isBefore(endDate) && iterationCount < maxIterations) {
            iterationCount++

            when (task.repeatType) {
                RepeatType.DAILY -> targetDate = targetDate.plusDays(task.repeatInterval.toLong())
                RepeatType.WEEKLY -> targetDate = targetDate.plusWeeks(1)
                RepeatType.MONTHLY -> targetDate = targetDate.plusMonths(1)
                RepeatType.YEARLY -> targetDate = targetDate.plusYears(1)
                RepeatType.CUSTOM -> targetDate = targetDate.plusDays(task.repeatInterval.toLong())
                else -> break
            }

            if (targetDate.isBefore(endDate)) {
                val existingTasks = taskDao.getTasksByDateSync(targetDate)
                val hasExisting = existingTasks.any {
                    it.taskItem == task.taskItem &&
                            it.isRepeating == task.isRepeating &&
                            it.repeatType == task.repeatType
                }

                if (!hasExisting) {
                    val newTask = task.copy(
                        id = 0, // Yeni ID alacak
                        date = targetDate,
                        isCompleted = false,
                        createdAt = System.currentTimeMillis()
                    )
                    insertTask(newTask)
                }
            }
        }
    }
}
