package com.example.reminder.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.reminder.data.CategoryDefaults
import com.example.reminder.data.TaskCategory

@Composable
fun CategoryManagementDialog(
    categories: List<TaskCategory>,
    onDismiss: () -> Unit,
    onAddCategory: (String, Long, String) -> Unit,
    onEditCategory: (TaskCategory) -> Unit,
    onDeleteCategory: (TaskCategory) -> Unit
) {
    var showUpsertDialog by remember { mutableStateOf<TaskCategory?>(null) }
    var isAdding by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kategorileri Yönet",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    IconButton(onClick = { isAdding = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Kategori Ekle"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (categories.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Henüz kategori eklenmemiş.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories) { category ->
                            CategoryItem(
                                category = category,
                                onEdit = { showUpsertDialog = category },
                                onDelete = { onDeleteCategory(category) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Kapat")
                    }
                }
            }
        }
    }

    if (isAdding) {
        UpsertCategoryDialog(
            onDismiss = { isAdding = false },
            onConfirm = { name, color ->
                onAddCategory(name, color, "") // Icon is not handled yet
                isAdding = false
            }
        )
    }

    showUpsertDialog?.let { category ->
        UpsertCategoryDialog(
            category = category,
            onDismiss = { showUpsertDialog = null },
            onConfirm = { name, color ->
                onEditCategory(category.copy(name = name, color = color))
                showUpsertDialog = null
            }
        )
    }
}

@Composable
private fun CategoryItem(
    category: TaskCategory,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(CategoryDefaults.getColorFromLong(category.color), CircleShape)
                )
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Düzenle",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Sil",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun UpsertCategoryDialog(
    category: TaskCategory? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit
) {
    var categoryName by remember { mutableStateOf(category?.name ?: "") }
    val predefinedColors = CategoryDefaults.getPredefinedColors()
    var selectedColor by remember { mutableStateOf(category?.color ?: predefinedColors.first().value.toLong()) }

    val isNameValid = categoryName.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (category == null) "Yeni Kategori Ekle" else "Kategoriyi Düzenle")
        },
        text = {
            Column {
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it },
                    label = { Text("Kategori Adı") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = !isNameValid
                )
                Spacer(Modifier.height(24.dp))
                Text("Renk", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                ColorPicker(
                    colors = predefinedColors,
                    selectedColor = selectedColor,
                    onColorSelected = { selectedColor = it.value.toLong() }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(categoryName, selectedColor) },
                enabled = isNameValid
            ) {
                Text(if (category == null) "Ekle" else "Güncelle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
private fun ColorPicker(
    colors: List<Color>,
    selectedColor: Long,
    onColorSelected: (Color) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(colors) { color ->
            val isSelected = color.value.toLong() == selectedColor
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .clickable { onColorSelected(color) }
                    .then(
                        if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape) else Modifier
                    )
            )
        }
    }
}
