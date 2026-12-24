package com.example.lifeos.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lifeos.R
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun CalendarView(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    taskDates: Set<LocalDate> = emptySet(),
    eventDates: Set<LocalDate> = emptySet(),
    overdueDates: Set<LocalDate> = emptySet(),
    specialDayDatesIn: (Int) -> Set<LocalDate> = { emptySet() },
    contentPadding: Dp = 20.dp,
    latestDate: LocalDate? = null,
    recordedDates: Set<LocalDate> = emptySet(),
    onMonthChanged: (YearMonth) -> Unit = {},
) {
    var currentMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }

    // Keep the visible month in sync when selection changes externally
    // (notification deep link, quick add, etc.).
    LaunchedEffect(selectedDate) {
        val monthOfSelected = YearMonth.from(selectedDate)
        if (currentMonth != monthOfSelected) {
            currentMonth = monthOfSelected
        }
    }

    LaunchedEffect(currentMonth) {
        onMonthChanged(currentMonth)
    }

    AppSurface(modifier = modifier, contentPadding = contentPadding) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { currentMonth = currentMonth.minusMonths(1) },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Icon(
                    Icons.Default.ChevronLeft,
                    contentDescription = "Önceki ay",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("tr"))} ${currentMonth.year}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            IconButton(
                onClick = { currentMonth = currentMonth.plusMonths(1) },
                enabled = latestDate == null || currentMonth < YearMonth.from(latestDate),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = "Sonraki ay",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz").forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val specialDayDates = specialDayDatesIn(currentMonth.year)
        val firstDayOfMonth = currentMonth.atDay(1)
        val lastDayOfMonth = currentMonth.atEndOfMonth()
        val startDate = firstDayOfMonth.minusDays((firstDayOfMonth.dayOfWeek.value - 1).toLong())
        val endDate = lastDayOfMonth.plusDays((7 - lastDayOfMonth.dayOfWeek.value).toLong())

        val dates = buildList {
            var current = startDate
            while (!current.isAfter(endDate)) {
                add(current)
                current = current.plusDays(1)
            }
        }

        val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
        val rows = (totalDays + 6) / 7
        val cellSize = 44.dp
        val vSpacing = 8.dp
        val gridHeight = (cellSize * rows) + (vSpacing * (rows - 1))

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            verticalArrangement = Arrangement.spacedBy(vSpacing),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(gridHeight),
            userScrollEnabled = false,
        ) {
            items(dates) { date ->
                DayCell(
                    date = date,
                    isSelected = date == selectedDate,
                    isCurrentMonth = date.month == currentMonth.month,
                    isToday = date == LocalDate.now(),
                    hasTask = date in taskDates || date in recordedDates,
                    enabled = latestDate == null || date <= latestDate,
                    hasHabitRecord = date in recordedDates,
                    hasEvent = eventDates.contains(date),
                    isOverdue = overdueDates.contains(date),
                    hasSpecialDay = date in specialDayDates,
                ) {
                    onDateSelected(date)
                }
            }
        }
    }
}

@Composable
fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isCurrentMonth: Boolean,
    isToday: Boolean,
    hasTask: Boolean,
    hasEvent: Boolean = false,
    isOverdue: Boolean = false,
    hasSpecialDay: Boolean = false,
    enabled: Boolean = true,
    hasHabitRecord: Boolean = false,
    onClick: () -> Unit,
) {
    val backgroundColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    val recordLabel = if (hasHabitRecord) {
        val dateLabel = date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr-TR")))
        stringResource(R.string.habit_calendar_recorded_day, dateLabel)
    } else {
        null
    }
    val textColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        !isCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp),
                    )
                } else {
                    Modifier
                },
            )
            .background(backgroundColor)
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (recordLabel != null) Modifier.semantics { contentDescription = recordLabel } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = textColor,
                fontSize = 14.sp,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
            )
            if ((hasTask || hasEvent || isOverdue || hasSpecialDay) && isCurrentMonth) {
                Spacer(modifier = Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (hasTask || isOverdue) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isOverdue -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.tertiary
                                    },
                                    shape = CircleShape,
                                ),
                        )
                    }
                    if (hasEvent) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                    shape = CircleShape,
                                ),
                        )
                    }
                    if (hasSpecialDay) {
                        val specialDayCd = stringResource(R.string.person_special_day)
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .semantics { contentDescription = specialDayCd }
                                .background(
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }
        }
    }
}
