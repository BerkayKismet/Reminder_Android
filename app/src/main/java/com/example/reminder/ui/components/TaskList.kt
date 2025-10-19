package com.example.reminder.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.reminder.data.Priority
import com.example.reminder.data.RepeatType
import com.example.reminder.data.Task
import com.example.reminder.data.TaskCategory
import kotlin.math.roundToInt

enum class DragAnchors {
    Start,
    Center,
    End,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskList(
    tasks: List<Task>,
    onTaskCompleted: (Long, Boolean) -> Unit,
    onTaskDeleted: (Task) -> Unit,
    onTaskDeletedCompletely: (Task) -> Unit,
    modifier: Modifier = Modifier,
    selectedCategoryFilter: Long? = null,
    categories: List<TaskCategory> = emptyList(),
    useInternalScrolling: Boolean = true
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var taskToDelete by remember { mutableStateOf<Task?>(null) }

    val sortedTasks = remember(tasks) {
        tasks.sortedWith(compareBy<Task> { it.isCompleted }
            .thenBy { it.priority.ordinal } 
            .thenBy { it.taskItem })
    }

    if (useInternalScrolling) {
        Card(
            modifier = modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                TaskListHeader(
                    selectedCategoryFilter = selectedCategoryFilter,
                    categories = categories,
                    taskCount = sortedTasks.size
                )

                if (sortedTasks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val completedCount = sortedTasks.count { it.isCompleted }
                    val totalCount = sortedTasks.size
                    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tamamlanan: $completedCount/$totalCount", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (progress >= 1f) {
                            Text("Tebrikler! 🎉", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (sortedTasks.isEmpty()) {
                    TaskListEmptyState(selectedCategoryFilter = selectedCategoryFilter, categories = categories)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sortedTasks.forEach { task ->
                            SwipeToDeleteTaskItem(
                                task = task,
                                onCheckedChange = { isChecked -> onTaskCompleted(task.id, isChecked) },
                                onDeleteClick = { taskToDelete = task; showDeleteDialog = true },
                                categories = categories
                            )
                        }
                    }
                }
            }
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                TaskListHeader(selectedCategoryFilter, categories, sortedTasks.size)
                if (sortedTasks.isNotEmpty()) {
                    // Progress summary
                }
                if (sortedTasks.isEmpty()) {
                    TaskListEmptyState(selectedCategoryFilter, categories)
                }
            }
        }
    }

    if (showDeleteDialog && taskToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false; taskToDelete = null },
            title = { Text("Görevi Sil") },
            text = { Text(if (taskToDelete!!.isRepeating) "Bu tekrarlayan bir görevdir. Nasıl silmek istersiniz?" else "Bu görevi silmek istediğinize emin misiniz?") },
            confirmButton = {
                if (taskToDelete!!.isRepeating) {
                    Column {
                        TextButton(onClick = { onTaskDeleted(taskToDelete!!); showDeleteDialog = false; taskToDelete = null }) { Text("Sadece Bu Tarihi Sil") }
                        TextButton(onClick = { onTaskDeletedCompletely(taskToDelete!!); showDeleteDialog = false; taskToDelete = null }) { Text("Tüm Tekrarları Sil") }
                    }
                } else {
                    TextButton(onClick = { onTaskDeleted(taskToDelete!!); showDeleteDialog = false; taskToDelete = null }) { Text("Sil") }
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false; taskToDelete = null }) { Text("İptal") } }
        )
    }
}

@Composable
private fun TaskListHeader(selectedCategoryFilter: Long?, categories: List<TaskCategory>, taskCount: Int) {
    // ... Same as before ...
}

@Composable
private fun TaskListEmptyState(selectedCategoryFilter: Long?, categories: List<TaskCategory>) {
    // ... Same as before ...
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeToDeleteTaskItem(
    task: Task,
    onCheckedChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    categories: List<TaskCategory> = emptyList()
) {
    val density = LocalDensity.current
    val defaultActionSize = 80.dp
    val actionSizePx = with(density) { defaultActionSize.toPx() }
    val endActionSizePx = with(density) { (defaultActionSize * 2).toPx() }

    val anchors = remember { DraggableAnchors { 
        DragAnchors.Start at actionSizePx
        DragAnchors.Center at 0f
        DragAnchors.End at -endActionSizePx
    } }

    val state = remember {
        AnchoredDraggableState(
            initialValue = DragAnchors.Center,
            anchors = anchors,
            positionalThreshold = { distance: Float -> distance * 0.5f },
            velocityThreshold = { with(density) { 100.dp.toPx() } },
            snapAnimationSpec = spring(),
            decayAnimationSpec = exponentialDecay()
        )
    }

    Box(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).anchoredDraggable(state, Orientation.Horizontal)
    ) {
        Row(modifier = Modifier.matchParentSize(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(modifier = Modifier.width(defaultActionSize).fillMaxHeight().background(if (task.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Icon(if (task.isCompleted) Icons.Default.Check else Icons.Default.Done, null, tint = Color.White)
            }
            Box(modifier = Modifier.width(defaultActionSize * 2).fillMaxHeight().background(MaterialTheme.colorScheme.error), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Delete, "Sil", tint = Color.White)
            }
        }

        val elevation = if (state.offset != 0f) 4.dp else 1.dp
        Card(
            modifier = Modifier.fillMaxWidth().offset { IntOffset(state.offset.roundToInt(), 0) },
            elevation = CardDefaults.cardElevation(defaultElevation = elevation),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = if (task.isCompleted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
        ) {
            TaskItemContent(task, onCheckedChange, onDeleteClick, categories)
        }
    }

    LaunchedEffect(state.currentValue) {
        if (state.currentValue == state.targetValue) {
            when (state.currentValue) {
                DragAnchors.Start -> { onCheckedChange(!task.isCompleted); state.animateTo(DragAnchors.Center) }
                DragAnchors.End -> { onDeleteClick(); state.animateTo(DragAnchors.Center) }
                else -> {}
            }
        }
    }
}

@Composable
private fun TaskItemContent(task: Task, onCheckedChange: (Boolean) -> Unit, onDeleteClick: () -> Unit, categories: List<TaskCategory>) {
    val textColor by animateColorAsState(if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface, label="")
    val category = categories.find { it.id == task.categoryId }
    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Checkbox(task.isCompleted, onCheckedChange, modifier = Modifier.padding(end = 8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                category?.let { Text(it.name, fontSize = 10.sp, color = Color(it.color), fontWeight = FontWeight.Medium, modifier = Modifier.padding(end = 8.dp)) }
                if (task.priority != Priority.NONE) {
                    // Priority indicator styling
                    Spacer(modifier = Modifier.width(8.dp))
                }
                if (task.hasNotification) {
                    Text("🔔 ${task.notificationTime}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(task.taskItem, fontSize = 16.sp, textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null, color = textColor)
            if (task.isRepeating) {
                Text("🔄 ${getRepeatTypeDisplayName(task.repeatType)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }
        IconButton(onClick = onDeleteClick, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Delete, "Sil", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp)) }
    }
}

private fun getRepeatTypeDisplayName(repeatType: RepeatType): String {
    return when (repeatType) {
        RepeatType.DAILY -> "Her gün"
        RepeatType.WEEKLY -> "Her hafta"
        RepeatType.MONTHLY -> "Aylık"
        RepeatType.YEARLY -> "Yıllık"
        RepeatType.CUSTOM -> "Özel"
        RepeatType.NONE -> ""
    }
}
