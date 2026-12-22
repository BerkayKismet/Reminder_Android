package com.example.lifeos.data.preferences

import com.example.lifeos.data.mapper.ContextReminderPolicyEncoding
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.lifeos.data.backup.optLocalDate
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.HabitUnit
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.JournalEditorDraft
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.data.mapper.RepeatOptionsStorage
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.TaskEditorDraft
import com.example.lifeos.domain.repository.EditorDraftRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.editorDraftDataStore by preferencesDataStore(name = "editor_drafts")

@Singleton
class DefaultEditorDraftRepository @Inject constructor(
    @ApplicationContext context: Context,
) : EditorDraftRepository {
    private val store = context.editorDraftDataStore

    override val taskDraft: Flow<TaskEditorDraft?> = store.data.map { prefs ->
        prefs[Keys.TASK_JSON]?.let(::decodeTaskDraft)
    }

    override val journalDraft: Flow<JournalEditorDraft?> = store.data.map { prefs ->
        prefs[Keys.JOURNAL_JSON]?.let(::decodeJournalDraft)
    }

    override suspend fun saveTaskDraft(draft: TaskEditorDraft) {
        store.edit { it[Keys.TASK_JSON] = encodeTaskDraft(draft) }
    }

    override suspend fun clearTaskDraft() {
        store.edit { it.remove(Keys.TASK_JSON) }
    }

    override suspend fun saveJournalDraft(draft: JournalEditorDraft) {
        store.edit { it[Keys.JOURNAL_JSON] = encodeJournalDraft(draft) }
    }

    override suspend fun clearJournalDraft() {
        store.edit { it.remove(Keys.JOURNAL_JSON) }
    }

    private object Keys {
        val TASK_JSON = stringPreferencesKey("task_draft_json")
        val JOURNAL_JSON = stringPreferencesKey("journal_draft_json")
    }
}

internal fun encodeTaskDraft(draft: TaskEditorDraft): String =
    JSONObject()
        .put("editingTaskId", draft.editingTaskId)
        .put("title", draft.title)
        .put("description", draft.description)
        .put("date", draft.date?.toString() ?: JSONObject.NULL)
        .put("kind", draft.kind.name)
        .put("categoryId", draft.categoryId)
        .put("notificationTime", draft.notificationTime.toString())
        .put("planTime", draft.planTime?.toString())
        .put("deadlineDate", draft.deadlineDate?.toString())
        .put("allDayEventDays", draft.allDayEventDays)
        .put("scheduleZoneId", draft.scheduleZoneId)
        .put("hasNotification", draft.hasNotification)
        .put(
            "remindBeforeOffsets",
            JSONArray().apply { draft.remindBeforeOffsets.forEach { put(it) } },
        )
        .put("isRepeating", draft.isRepeating)
        .put("repeatType", draft.repeatType.name)
        .put("repeatOptions", RepeatOptionsStorage.encode(draft.repeatOptions))
        .put("repeatInterval", draft.repeatInterval)
        .put("estimatedMinutes", draft.estimatedMinutes)
        .put("habitTargetPerDay", draft.habitTargetPerDay)
        .put("habitUnit", draft.habitUnit)
        .put("habitTargetPerWeek", draft.habitTargetPerWeek)
        .put("isMedication", draft.isMedication)
        .put("doseLabel", draft.doseLabel)
        .put("doseWindowMinutes", draft.doseWindowMinutes)
        .put("contextTrigger", draft.contextTrigger.name)
        .put("contextTag", draft.contextTag)
        .put(
            "tags",
            JSONArray().apply { draft.tags.forEach { put(it) } },
        )
        .put("placeKey", draft.placeKey)
        .put("wifiSsid", draft.wifiSsid)
        .put("bluetoothName", draft.bluetoothName)
        .put("contextReminderPolicy", ContextReminderPolicyEncoding.encode(draft.contextReminderPolicy))
        .put("personId", draft.personId)
        .put("assetId", draft.assetId)
        .put("sharedListId", draft.sharedListId)
        .put("projectId", draft.projectId)
        .put("gtdStatus", draft.gtdStatus.name)
        .put("blockedByTaskId", draft.blockedByTaskId)
        .put("additionalPrerequisiteIds", JSONArray(draft.additionalPrerequisiteIds))
        .put("isStarred", draft.isStarred)
        .put("isPrivate", draft.isPrivate)
        .put(
            "subtasks",
            JSONArray().apply {
                draft.subtasks.forEach { sub ->
                    put(
                        JSONObject()
                            .put("id", sub.id)
                            .put("title", sub.title)
                            .put("isCompleted", sub.isCompleted),
                    )
                }
            },
        )
        .put("updatedAtEpochMillis", draft.updatedAtEpochMillis)
        .toString()

internal fun decodeTaskDraft(raw: String): TaskEditorDraft? = runCatching {
    val obj = JSONObject(raw)
    TaskEditorDraft(
        editingTaskId = if (obj.isNull("editingTaskId")) null else obj.optLong("editingTaskId"),
        title = obj.optString("title", ""),
        description = obj.optString("description", ""),
        date = if (obj.isNull("date")) {
            null
        } else {
            runCatching { LocalDate.parse(obj.getString("date")) }.getOrNull()
        },
        kind = LifeItemKind.fromStorage(obj.optString("kind", LifeItemKind.TASK.name)),
        categoryId = if (obj.isNull("categoryId")) null else obj.optLong("categoryId"),
        notificationTime = runCatching {
            LocalTime.parse(obj.optString("notificationTime", "09:00"))
        }.getOrDefault(LocalTime.of(9, 0)),
        deadlineDate = obj.optLocalDate("deadlineDate"),
        allDayEventDays = obj.optInt("allDayEventDays").takeIf { it > 0 },
        scheduleZoneId = obj.optString("scheduleZoneId").takeIf { it.isNotBlank() },
        planTime = obj.optString("planTime").takeIf { it.isNotBlank() }?.let {
            runCatching { LocalTime.parse(it) }.getOrNull()
        },
        hasNotification = obj.optBoolean("hasNotification", true),
        remindBeforeOffsets = obj.optJSONArray("remindBeforeOffsets").toIntList()
            .ifEmpty { listOf(0) },
        isRepeating = obj.optBoolean("isRepeating", false),
        repeatOptions = RepeatOptionsStorage.decode(obj.optString("repeatOptions")),
        repeatType = runCatching {
            RepeatType.valueOf(obj.optString("repeatType", RepeatType.NONE.name))
        }.getOrDefault(RepeatType.NONE),
        repeatInterval = obj.optInt("repeatInterval", 1).coerceAtLeast(1),
        estimatedMinutes = if (obj.isNull("estimatedMinutes")) {
            null
        } else {
            obj.optInt("estimatedMinutes").takeIf { it > 0 }
        },
        habitTargetPerDay = obj.optInt("habitTargetPerDay", 1).coerceAtLeast(1),
        habitUnit = HabitUnit.from(obj.optString("habitUnit")).name,
        habitTargetPerWeek = obj.optInt("habitTargetPerWeek", 0).coerceIn(0, 7),
        isMedication = obj.optBoolean("isMedication", false),
        doseLabel = obj.optString("doseLabel").trim().takeIf { it.isNotEmpty() },
        doseWindowMinutes = if (obj.isNull("doseWindowMinutes")) {
            null
        } else {
            obj.optInt("doseWindowMinutes").coerceIn(5, 24 * 60)
        },
        contextTrigger = ContextTriggerType.fromStorage(
            obj.optString("contextTrigger", ContextTriggerType.NONE.name),
        ),
        contextTag = obj.optString("contextTag").trim().takeIf { it.isNotEmpty() },
        tags = obj.optJSONArray("tags").toStringList(),
        placeKey = obj.optString("placeKey").trim().takeIf { it.isNotEmpty() },
        wifiSsid = obj.optString("wifiSsid").trim().takeIf { it.isNotEmpty() },
        contextReminderPolicy = ContextReminderPolicyEncoding.decode(obj.optString("contextReminderPolicy")),
        bluetoothName = obj.optString("bluetoothName").trim().takeIf { it.isNotEmpty() },
        personId = if (obj.isNull("personId")) null else obj.optLong("personId"),
        assetId = if (obj.isNull("assetId")) null else obj.optLong("assetId"),
        sharedListId = if (obj.isNull("sharedListId")) null else obj.optLong("sharedListId"),
        projectId = if (obj.isNull("projectId")) null else obj.optLong("projectId"),
        gtdStatus = GtdStatus.fromStorage(obj.optString("gtdStatus", GtdStatus.INBOX.name)),
        additionalPrerequisiteIds = obj.optJSONArray("additionalPrerequisiteIds")?.let { ids ->
            (0 until ids.length()).map { ids.optLong(it) }.filter { it > 0 }.distinct()
        }.orEmpty(),
        blockedByTaskId = if (obj.isNull("blockedByTaskId")) {
            null
        } else {
            obj.optLong("blockedByTaskId")
        },
        isStarred = obj.optBoolean("isStarred", false),
        isPrivate = obj.optBoolean("isPrivate", false),
        subtasks = obj.optJSONArray("subtasks").toSubTasks(),
        updatedAtEpochMillis = obj.optLong("updatedAtEpochMillis", 0L),
    )
}.getOrNull()

internal fun encodeJournalDraft(draft: JournalEditorDraft): String =
    JSONObject()
        .put("entryId", draft.entryId)
        .put("entryDate", draft.entryDate.toString())
        .put("body", draft.body)
        .put("updatedAtEpochMillis", draft.updatedAtEpochMillis)
        .toString()

internal fun decodeJournalDraft(raw: String): JournalEditorDraft? = runCatching {
    val obj = JSONObject(raw)
    JournalEditorDraft(
        entryId = obj.optLong("entryId", 0L),
        entryDate = LocalDate.parse(obj.getString("entryDate")),
        body = obj.optString("body", ""),
        updatedAtEpochMillis = obj.optLong("updatedAtEpochMillis", 0L),
    )
}.getOrNull()

private fun JSONArray?.toIntList(): List<Int> {
    if (this == null) return emptyList()
    return buildList {
        for (i in 0 until length()) add(optInt(i))
    }
}

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return buildList {
        for (i in 0 until length()) {
            val value = optString(i).trim()
            if (value.isNotEmpty()) add(value)
        }
    }
}

private fun JSONArray?.toSubTasks(): List<SubTask> {
    if (this == null) return emptyList()
    return buildList {
        for (i in 0 until length()) {
            val obj = optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            if (title.isEmpty()) continue
            add(
                SubTask(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    title = title,
                    isCompleted = obj.optBoolean("isCompleted", false),
                ),
            )
        }
    }
}
