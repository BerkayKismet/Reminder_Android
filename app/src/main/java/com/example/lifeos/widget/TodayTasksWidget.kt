package com.example.lifeos.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import com.example.lifeos.AppShortcutIntents
import com.example.lifeos.MainActivity
import com.example.lifeos.R
import com.example.lifeos.di.ReminderEntryPoint
import com.example.lifeos.domain.TodayWidgetComposer
import com.example.lifeos.domain.TodayWidgetItem
import com.example.lifeos.domain.TodayWidgetItemKind
import com.example.lifeos.domain.TodayWidgetSummaryCalculator
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.notification.AlarmScheduleResult
import com.example.lifeos.notification.TaskAlarmScheduler
import com.example.lifeos.ui.theme.DarkColorScheme
import com.example.lifeos.ui.theme.LightColorScheme
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import java.time.LocalDate

private val WidgetColors = ColorProviders(light = LightColorScheme, dark = DarkColorScheme)

class TodayTasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ReminderEntryPoint::class.java,
        )
        val today = LocalDate.now()
        val dayTasks = entryPoint.taskRepository().getTasksByDateSync(today)
        val habits = entryPoint.habitRepository().getActiveHabits()
        val completions = entryPoint.habitRepository().getCompletionsForDate(today)
        val items = TodayWidgetComposer.compose(
            dayTasks = dayTasks,
            habits = habits,
            completions = completions,
            maxItems = MAX_ITEMS,
        )
        val summary = TodayWidgetSummaryCalculator.from(items)
        val title = context.getString(R.string.widget_title)
        val empty = context.getString(R.string.widget_empty)
        val addLabel = context.getString(R.string.widget_add_task)
        val summaryLabel = context.getString(
            R.string.widget_summary,
            summary.openTimedCount,
            summary.habitsRemaining,
        )
        val snoozeMinutes = entryPoint.userPreferencesRepository()
            .preferencesFlow
            .first()
            .snoozeMinutes
        val snoozeLabel = context.getString(R.string.widget_snooze, snoozeMinutes)
        val kindTask = context.getString(R.string.kind_task)
        val kindEvent = context.getString(R.string.kind_event)
        val kindHabit = context.getString(R.string.kind_habit)
        val todayLabel = context.getString(R.string.widget_open_today)
        val focusLabel = context.getString(R.string.widget_open_focus)
        val journalLabel = context.getString(R.string.widget_open_journal)

        provideContent {
            GlanceTheme(colors = WidgetColors) {
                WidgetContent(
                    items = items,
                    title = title,
                    summaryText = summaryLabel,
                    emptyText = empty,
                    addLabel = addLabel,
                    snoozeLabel = snoozeLabel,
                    kindLabels = WidgetKindLabels(
                        task = kindTask,
                        event = kindEvent,
                        habit = kindHabit,
                    ),
                    todayLabel = todayLabel,
                    focusLabel = focusLabel,
                    journalLabel = journalLabel,
                    openAppIntent = quickAddIntent(context),
                    todayIntent = todayBriefIntent(context),
                    focusIntent = focusIntent(context),
                    journalIntent = journalIntent(context),
                )
            }
        }
    }

    companion object {
        private const val MAX_ITEMS = 8
        const val EXTRA_OPEN_QUICK_ADD = "extra_open_quick_add"

        suspend fun refreshAll(context: Context) {
            TodayTasksWidget().updateAll(context)
        }

        fun quickAddIntent(context: Context): Intent {
            return Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_QUICK_ADD, true)
            }
        }

        fun todayBriefIntent(context: Context): Intent {
            return Intent(context, MainActivity::class.java).apply {
                action = AppShortcutIntents.ACTION_TODAY_BRIEF
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        }

        fun focusIntent(context: Context): Intent {
            return Intent(context, MainActivity::class.java).apply {
                action = AppShortcutIntents.ACTION_OPEN_FOCUS
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(AppShortcutIntents.EXTRA_OPEN_FOCUS, true)
            }
        }

        fun journalIntent(context: Context): Intent {
            return Intent(context, MainActivity::class.java).apply {
                action = AppShortcutIntents.ACTION_OPEN_JOURNAL
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(AppShortcutIntents.EXTRA_OPEN_JOURNAL, true)
            }
        }
    }
}

private data class WidgetKindLabels(
    val task: String,
    val event: String,
    val habit: String,
)

@Composable
private fun WidgetContent(
    items: List<TodayWidgetItem>,
    title: String,
    summaryText: String,
    emptyText: String,
    addLabel: String,
    snoozeLabel: String,
    kindLabels: WidgetKindLabels,
    todayLabel: String,
    focusLabel: String,
    journalLabel: String,
    openAppIntent: Intent,
    todayIntent: Intent,
    focusIntent: Intent,
    journalIntent: Intent,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .padding(12.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "+",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier
                    .clickable(actionStartActivity(openAppIntent))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Text(
            text = summaryText,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 12.sp,
            ),
            modifier = GlanceModifier
                .padding(top = 4.dp)
                .clickable(actionStartActivity(todayIntent)),
        )
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = todayLabel,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier
                    .clickable(actionStartActivity(todayIntent))
                    .padding(end = 10.dp),
            )
            Text(
                text = focusLabel,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier
                    .clickable(actionStartActivity(focusIntent))
                    .padding(end = 10.dp),
            )
            Text(
                text = journalLabel,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier.clickable(actionStartActivity(journalIntent)),
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))

        if (items.isEmpty()) {
            Text(
                text = emptyText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 13.sp
                ),
                modifier = GlanceModifier.padding(top = 8.dp)
            )
            Spacer(modifier = GlanceModifier.height(8.dp))
            Text(
                text = addLabel,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = GlanceModifier.clickable(actionStartActivity(openAppIntent))
            )
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxWidth()) {
                items(items, itemId = { it.id }) { item ->
                    WidgetItemRow(
                        item = item,
                        snoozeLabel = snoozeLabel,
                        kindLabels = kindLabels,
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetItemRow(
    item: TodayWidgetItem,
    snoozeLabel: String,
    kindLabels: WidgetKindLabels,
) {
    val kindLabel = when (item.itemKind) {
        TodayWidgetItemKind.TASK -> kindLabels.task
        TodayWidgetItemKind.EVENT -> kindLabels.event
        TodayWidgetItemKind.HABIT -> kindLabels.habit
    }
    val detail = listOfNotNull(kindLabel, item.subtitle).joinToString(" · ")

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CheckBox(
            checked = item.checked,
            onCheckedChange = if (item.canToggle) {
                actionRunCallback<ToggleWidgetItemAction>(
                    actionParametersOf(
                        ItemIdKey to item.id,
                        ItemKindKey to item.itemKind.name,
                    )
                )
            } else {
                null
            },
            modifier = GlanceModifier.padding(end = 8.dp)
        )
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = item.title,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 14.sp,
                    textDecoration = if (item.checked) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    }
                ),
                maxLines = 1
            )
            Text(
                text = detail,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
        }
        if (item.showSnooze) {
            Text(
                text = snoozeLabel,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = GlanceModifier
                    .clickable(
                        actionRunCallback<SnoozeTaskAction>(
                            actionParametersOf(ItemIdKey to item.id)
                        )
                    )
                    .padding(start = 4.dp, end = 2.dp)
            )
        }
    }
}

private val ItemIdKey = ActionParameters.Key<Long>("item_id")
private val ItemKindKey = ActionParameters.Key<String>("item_kind")

class ToggleWidgetItemAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val itemId = parameters[ItemIdKey] ?: return
        val kindName = parameters[ItemKindKey].orEmpty()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ReminderEntryPoint::class.java
        )
        when (kindName) {
            TodayWidgetItemKind.HABIT.name -> {
                val alarmScheduler = entryPoint.alarmScheduler()
                val result = entryPoint.toggleHabitCompletionUseCase()(itemId)
                val habit = result.habit
                if (habit != null && habit.hasNotification) {
                    if (result.isDoneForDate) {
                        alarmScheduler.cancelNotification(habit.id)
                    } else if (!habit.isArchived) {
                        alarmScheduler.scheduleNotification(habit)
                    }
                }
            }
            TodayWidgetItemKind.TASK.name,
            TodayWidgetItemKind.EVENT.name,
            -> {
                val existing = entryPoint.taskRepository().getTaskById(itemId) ?: return
                if (existing.kind == LifeItemKind.HABIT ||
                    existing.kind == LifeItemKind.NOTE ||
                    existing.kind == LifeItemKind.REMINDER
                ) {
                    return
                }
                val completed = !existing.isCompleted
                // Widget diyalog gösteremez; engelli görevde force ile tamamla.
                val result = entryPoint.toggleTaskCompletionUseCase()(
                    taskId = itemId,
                    isCompleted = completed,
                    forceBlocked = true,
                )
                entryPoint.taskNotificationCoordinator().syncAfterCompletion(result)
            }
            else -> return
        }
        TodayTasksWidget().update(context, glanceId)
    }
}

class SnoozeTaskAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[ItemIdKey] ?: return
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ReminderEntryPoint::class.java
        )
        val repository = entryPoint.taskRepository()
        val alarmScheduler = entryPoint.alarmScheduler()
        val preferences = entryPoint.userPreferencesRepository().preferencesFlow.first()
        val task = repository.getTaskById(taskId) ?: return
        if (task.isCompleted) return
        if (task.kind != LifeItemKind.TASK && task.kind != LifeItemKind.EVENT) return

        val minutes = preferences.snoozeMinutes.coerceAtLeast(TaskAlarmScheduler.DEFAULT_SNOOZE_MINUTES)
        val millis = System.currentTimeMillis() + minutes * 60_000L
        if (alarmScheduler.scheduleOneTimeReminder(task, millis) ==
            AlarmScheduleResult.Scheduled
        ) {
            repository.updateTask(task.copy(rescheduleCount = task.rescheduleCount + 1))
        }
        TodayTasksWidget().update(context, glanceId)
    }
}

class TodayTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayTasksWidget()
}
