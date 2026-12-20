package com.example.lifeos.domain

import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SavedPlaceKeys
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.usecase.AddTaskParams
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Hızlı ekleme metnini [AddTaskParams] haline getirir (T4: günler, süre, tekrar).
 * Boş başlık veya seçilebilir kategori yoksa null.
 */
object QuickAddTaskCalculator {
    fun plan(
        rawTitle: String,
        selectedDate: LocalDate,
        explicitNotificationTime: LocalTime?,
        preferences: UserPreferences,
        categories: List<Category>,
        people: List<Person>,
        places: List<Place>,
        now: LocalDateTime,
        ignoredKinds: Set<QuickAddCueKind> = emptySet(),
    ): AddTaskParams? {
        val trimmed = rawTitle.trim()
        if (trimmed.isEmpty()) return null

        val parsed = QuickAddTextParser.parse(
            trimmed,
            today = now.toLocalDate(),
            ignoredKinds = ignoredKinds,
        )
        val resolvedTitle = parsed.title.ifBlank { trimmed }
        val relativeTarget = parsed.relativeHours?.let { now.plusHours(it) }
        val resolvedTime = relativeTarget?.toLocalTime()
            ?: parsed.time
            ?: explicitNotificationTime
        val explicitTime = (relativeTarget != null) ||
            (parsed.time != null) ||
            (explicitNotificationTime != null)
        val kind = parsed.kind ?: LifeItemKind.TASK
        val isContextReminder = (kind == LifeItemKind.REMINDER) &&
            (parsed.contextTrigger != null) &&
            (parsed.contextTrigger != ContextTriggerType.NONE)
        // T1: tarih/saat ipucu yoksa tarih uydurma; yalnız başlık → gelen kutusu.
        val resolvedDate = relativeTarget?.toLocalDate()
            ?: parsed.date
            ?: when {
                explicitTime || kind == LifeItemKind.EVENT || kind == LifeItemKind.HABIT ->
                    selectedDate
                isContextReminder -> null
                else -> null
            }

        val categoryId = preferences.defaultCategoryId
            ?.takeIf { id -> categories.any { it.id == id } }
            ?: categories.firstOrNull()?.id
            ?: return null

        val time = resolvedTime ?: preferences.defaultNotificationTime
        val personId = PersonMentionMatcher.resolve(parsed.personMention, people)?.id
        val resolvedPlace = parsed.placeKey?.let { key ->
            places.firstOrNull { it.key == key }
        }
        val placeLat = resolvedPlace?.latitude
        val placeLng = resolvedPlace?.longitude
        val placeCoords = when {
            placeLat != null && placeLng != null -> placeLat to placeLng
            parsed.placeKey == SavedPlaceKeys.HOME ->
                preferences.homeLatitude to preferences.homeLongitude
            parsed.placeKey == SavedPlaceKeys.WORK ->
                preferences.workLatitude to preferences.workLongitude
            else -> null to null
        }
        val placeLabel = resolvedPlace?.label ?: when (parsed.placeKey) {
            SavedPlaceKeys.HOME -> "Ev"
            SavedPlaceKeys.WORK -> "İş"
            else -> null
        }

        val recurring = parsed.isRecurring &&
            parsed.weekDays.isNotEmpty() &&
            resolvedDate != null &&
            kind != LifeItemKind.NOTE &&
            kind != LifeItemKind.HABIT &&
            !isContextReminder

        return AddTaskParams(
            title = resolvedTitle,
            description = "",
            date = resolvedDate,
            isRepeating = recurring,
            repeatInterval = if (recurring) 1 else 0,
            repeatType = if (recurring) RepeatType.WEEKLY else RepeatType.NONE,
            repeatOptions = RepeatOptions(
                weekDaysMask = if (recurring) FlexibleRepeatRules.toMask(parsed.weekDays) else 0,
            ),
            notificationTime = time,
            planTime = resolvedTime.takeUnless {
                kind == LifeItemKind.NOTE || kind == LifeItemKind.HABIT || isContextReminder
            },
            hasNotification = !isContextReminder &&
                kind != LifeItemKind.NOTE &&
                resolvedDate != null,
            remindBeforeOffsets = if (explicitTime) {
                listOf(0)
            } else {
                listOf(preferences.defaultRemindBeforeMinutes)
            },
            categoryId = categoryId,
            isStarred = false,
            kind = kind,
            estimatedMinutes = parsed.durationMinutes,
            contextTrigger = parsed.contextTrigger ?: ContextTriggerType.NONE,
            placeKey = parsed.placeKey,
            placeLabel = placeLabel,
            latitude = placeCoords.first,
            longitude = placeCoords.second,
            personId = personId,
            subtasks = emptyList(),
        )
    }
}
