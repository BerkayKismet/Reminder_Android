package com.example.reminder.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.reminder.data.Priority
import com.example.reminder.data.RepeatType
import com.example.reminder.data.TaskCategory
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onAddTask: (taskItem: String, isRepeating: Boolean, repeatInterval: Int, repeatType: RepeatType, notificationTime: LocalTime, hasNotification: Boolean, categoryId: Long, priority: Priority) -> Unit,
    categories: List<TaskCategory> = emptyList(),
    onManageCategories: () -> Unit = {}
) {
    var taskItem by remember { mutableStateOf("") }
    var isRepeating by remember { mutableStateOf(false) }
    var repeatType by remember { mutableStateOf(RepeatType.NONE) }
    var customInterval by remember { mutableStateOf("1") }
    var hasNotification by remember { mutableStateOf(true) }
    var notificationTime by remember { mutableStateOf(LocalTime.now()) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedPriority by remember { mutableStateOf(Priority.NONE) }

    val focusManager = LocalFocusManager.current
    var showTimePicker by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(
        initialHour = notificationTime.hour,
        initialMinute = notificationTime.minute
    )

    if (showTimePicker) {
        TimePickerDialog(
            onCancel = { showTimePicker = false },
            onConfirm = {
                notificationTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                showTimePicker = false
            }
        ) {
            TimePicker(state = timePickerState)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                    focusManager.clearFocus()
                },
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState())
                ) {
                    Text(text = "Yeni Görev Ekle", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                    OutlinedTextField(value = taskItem, onValueChange = { taskItem = it }, label = { Text("Görev Maddesi") }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))

                    Text(text = "Kategori:", fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 8.dp))
                    if (categories.isEmpty()) {
                        Text("Kategori bulunamadı.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                            items(categories) { category ->
                                UserCategoryChip(
                                    category = category,
                                    isSelected = selectedCategoryId == category.id,
                                    onClick = { selectedCategoryId = if (selectedCategoryId == category.id) null else category.id }
                                )
                            }
                        }
                    }

                    Text(text = "Öncelik:", fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                        items(Priority.values()) { priority ->
                            PriorityChip(
                                priority = priority,
                                isSelected = selectedPriority == priority,
                                onClick = { selectedPriority = if (selectedPriority == priority) Priority.NONE else priority }
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Bildirim Gönder", modifier = Modifier.weight(1f), fontSize = 16.sp)
                        Switch(checked = hasNotification, onCheckedChange = { hasNotification = it })
                    }

                    if (hasNotification) {
                        OutlinedTextField(
                            value = notificationTime.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Bildirim Saati") },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).clickable { showTimePicker = true },
                            trailingIcon = { Icon(imageVector = Icons.Default.AccessTime, contentDescription = "Saat Seç") }
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Tekrarlanan Görev", modifier = Modifier.weight(1f), fontSize = 16.sp)
                        Switch(checked = isRepeating, onCheckedChange = { isRepeating = it })
                    }

                    if (isRepeating) {
                        Text(text = "Tekrar Türü:", fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 8.dp))
                        RepeatType.values().filter { it != RepeatType.NONE }.forEach { type ->
                            Row(modifier = Modifier.fillMaxWidth().selectable(selected = repeatType == type, onClick = { repeatType = type }).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = repeatType == type, onClick = { repeatType = type })
                                Text(text = type.name, modifier = Modifier.padding(start = 8.dp))
                            }
                        }

                        if (repeatType == RepeatType.CUSTOM) {
                            OutlinedTextField(value = customInterval, onValueChange = { customInterval = it }, label = { Text("Kaç günde bir?") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("İptal") }
                        Button(
                            onClick = {
                                if (taskItem.isNotBlank() && selectedCategoryId != null) {
                                    val interval = if (isRepeating && repeatType == RepeatType.CUSTOM) customInterval.toIntOrNull() ?: 1 else 1
                                    onAddTask(taskItem, isRepeating, interval, repeatType, notificationTime, hasNotification, selectedCategoryId!!, selectedPriority)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = taskItem.isNotBlank() && selectedCategoryId != null
                        ) { Text("Ekle") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimePickerDialog(
    title: String = "Select Time",
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    toggle: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            modifier = Modifier.width(IntrinsicSize.Min).height(IntrinsicSize.Min).background(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface),
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp), text = title, style = MaterialTheme.typography.labelMedium)
                content()
                Row(modifier = Modifier.height(40.dp).fillMaxWidth()) {
                    toggle()
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onCancel) { Text("Cancel") }
                    TextButton(onClick = onConfirm) { Text("OK") }
                }
            }
        }
    }
}

@Composable
private fun UserCategoryChip(category: TaskCategory, isSelected: Boolean, onClick: () -> Unit) {
    val color = Color(category.color)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) color.copy(alpha = 0.2f) else Color.Transparent)
            .border(width = if (isSelected) 2.dp else 1.dp, color = if (isSelected) color else Color.Gray, shape = CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = category.name, fontSize = 12.sp, color = if (isSelected) color else Color.Gray)
    }
}

@Composable
private fun PriorityChip(priority: Priority, isSelected: Boolean, onClick: () -> Unit) {
    val color = when (priority) {
        Priority.HIGH -> Color.Red
        Priority.MEDIUM -> Color.Yellow
        Priority.LOW -> Color.Green
        Priority.NONE -> Color.Gray
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) color.copy(alpha = 0.2f) else Color.Transparent)
            .border(width = if (isSelected) 2.dp else 1.dp, color = if (isSelected) color else Color.Gray, shape = CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = priority.name, fontSize = 12.sp, color = if (isSelected) color else Color.Gray)
    }
}
