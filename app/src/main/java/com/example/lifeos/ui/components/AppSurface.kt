package com.example.lifeos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun reminderCardBorder(
    error: Boolean = false,
    selected: Boolean = false,
): BorderStroke? {
    val color = when {
        error -> MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
        else -> return null
    }
    return BorderStroke(width = 1.dp, color = color)
}

@Composable
fun AppSurface(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 20.dp,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = when {
            borderColor != null -> BorderStroke(width = 1.dp, color = borderColor)
            else -> null
        },
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}
