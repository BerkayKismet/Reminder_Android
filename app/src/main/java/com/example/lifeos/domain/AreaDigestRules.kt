package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.UserPreferences
import com.example.lifeos.domain.model.canSetOneTimeReminder

object AreaDigestRules {
    fun includes(task: Task, preferences: UserPreferences): Boolean =
        preferences.dailyDigestEnabled &&
            task.categoryId in preferences.dailyDigestCategoryIds &&
            task.canSetOneTimeReminder() &&
            UndatedInboxRules.canScheduleTimedAlarm(task) &&
            !task.isStarred &&
            !task.isMedication &&
            !task.hasContextTrigger
}
