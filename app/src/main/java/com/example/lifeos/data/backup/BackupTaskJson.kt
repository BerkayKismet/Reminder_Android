package com.example.lifeos.data.backup

import com.example.lifeos.data.mapper.ContextReminderPolicyEncoding
import com.example.lifeos.data.mapper.HabitPauseEncoding
import com.example.lifeos.data.mapper.DecisionNoteJson
import com.example.lifeos.data.mapper.RepeatOptionsStorage
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.backup.BackupFieldParsers
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.HabitUnit
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.data.mapper.SharedCompletionJson
import com.example.lifeos.data.mapper.SharedTaskAssignmentJson
import com.example.lifeos.data.mapper.ShoppingItemJson
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.PersonCommitmentKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.SubTask
import com.example.lifeos.domain.model.Task
import java.time.LocalTime
import java.util.UUID
import com.example.lifeos.data.mapper.TextRevisionJson
import org.json.JSONArray
import org.json.JSONObject

internal object BackupTaskJson {
    fun tasksToJson(tasks: List<Task>): JSONArray = tasks.toBackupJsonArray(::toJson)

    fun tasksFrom(array: JSONArray): List<Task> {
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    Task(
                        id = obj.getLong("id"),
                        title = obj.optString("title").ifBlank { obj.getString("taskItem") },
                        description = obj.optString("description", ""),
                        date = obj.optLocalDate("date"),
                        deadlineDate = obj.optLocalDate("deadlineDate"),
                        allDayEventDays = obj.optInt("allDayEventDays").takeIf { it > 0 },
                        scheduleZoneId = obj.optString("scheduleZoneId").takeIf { it.isNotBlank() },
                        icsEventKey = obj.optString("icsEventKey").takeIf { it.isNotBlank() },
                        decisionNote = obj.optJSONObject("decisionNote")?.let(DecisionNoteJson::fromJson),
                        decisionSourceId = obj.optLong("decisionSourceId").takeIf { it > 0 },
                        personCommitment = PersonCommitmentKind.fromStorage(obj.optString("personCommitment")),
                        assetDateKind = AssetDateKind.fromStorage(obj.optString("assetDateKind")),
                        shoppingItem = obj.optJSONObject("shoppingItem")?.let(ShoppingItemJson::decode),
                        sharedAssignment = obj.optJSONObject("sharedAssignment")
                            ?.let { SharedTaskAssignmentJson.decode(it.toString()) },
                        sharedRowReceivedAt = obj.optLong("sharedRowReceivedAt").takeIf { it > 0 },
                        sharedCompletion = obj.optJSONObject("sharedCompletion")
                            ?.let { SharedCompletionJson.decode(it.toString()) },
                        workPartSourceId = obj.optLong("workPartSourceId").takeIf { it > 0 },
                        mutedPlanningSuggestion = obj.optString("mutedPlanningSuggestion").takeIf { it.isNotBlank() },
                        isCompleted = obj.optBoolean("isCompleted", false),
                        isRepeating = obj.optBoolean("isRepeating", false),
                        repeatInterval = obj.optInt("repeatInterval", 0),
                        repeatOptions = RepeatOptionsStorage.decode(obj.optString("repeatOptions")),
                        repeatType = runCatching {
                            RepeatType.valueOf(obj.optString("repeatType", RepeatType.NONE.name))
                        }.getOrDefault(RepeatType.NONE),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        notificationTime = runCatching {
                            LocalTime.parse(obj.optString("notificationTime", "09:00"))
                        }.getOrDefault(LocalTime.of(9, 0)),
                        planTime = obj.optString("planTime").takeIf { it.isNotBlank() }?.let {
                            runCatching { LocalTime.parse(it) }.getOrNull()
                        },
                        hasNotification = obj.optBoolean("hasNotification", true),
                        remindBeforeOffsets = obj.parseRemindBeforeOffsets(),
                        categoryId = obj.getLong("categoryId"),
                        isStarred = obj.parseIsStarred(),
                        isPrivate = obj.optBoolean("isPrivate", false),
                        isArchived = obj.optBoolean("isArchived", false),
                        notebookId = obj.optLong("notebookId").takeIf { it > 0 },
                        isNotePinned = obj.optBoolean("isNotePinned", false),
                        textRevisions = TextRevisionJson.decode(obj.optJSONArray("textRevisions")),
                        manualOrder = obj.optInt("manualOrder", obj.optLong("id", 0L).toInt()),
                        seriesId = if (obj.isNull("seriesId")) null else obj.getLong("seriesId"),
                        kind = LifeItemKind.fromStorage(
                            obj.optString("kind").ifBlank {
                                obj.optString("itemKind", LifeItemKind.TASK.name)
                            },
                        ),
                        estimatedMinutes = if (obj.isNull("estimatedMinutes")) {
                            null
                        } else {
                            obj.optInt("estimatedMinutes").takeIf { it > 0 }
                        },
                        loggedMinutes = obj.optInt("loggedMinutes", 0).coerceAtLeast(0),
                        rescheduleCount = obj.optInt("rescheduleCount", 0).coerceAtLeast(0),
                        habitTargetPerDay = obj.optInt("habitTargetPerDay", 1).coerceAtLeast(1),
                        habitPauses = HabitPauseEncoding.decode(obj.optString("habitPauses")),
                        habitUnit = HabitUnit.from(obj.optString("habitUnit")).name,
                        habitTargetPerWeek = obj.optInt("habitTargetPerWeek", 0).coerceIn(0, 7),
                        isSkipped = obj.optBoolean("isSkipped", false),
                        isMedication = obj.optBoolean("isMedication", false),
                        doseLabel = obj.optString("doseLabel").trim()
                            .takeIf { it.isNotEmpty() },
                        doseWindowMinutes = obj.optIntOrNull("doseWindowMinutes")
                            ?.coerceIn(5, 24 * 60),
                        contextTrigger = ContextTriggerType.fromStorage(
                            obj.optString("contextTrigger", ContextTriggerType.NONE.name),
                        ),
                        contextTag = obj.optString("contextTag").trim()
                            .takeIf { it.isNotEmpty() },
                        tags = obj.optJSONArray("tags").toTagList(),
                        placeKey = obj.optString("placeKey").trim().takeIf { it.isNotEmpty() },
                        placeLabel = obj.optString("placeLabel").trim()
                            .takeIf { it.isNotEmpty() },
                        latitude = if (obj.isNull("latitude")) null else obj.optDouble("latitude"),
                        longitude = if (obj.isNull("longitude")) {
                            null
                        } else {
                            obj.optDouble("longitude")
                        },
                        geofenceRadiusMeters = obj.optInt("geofenceRadiusMeters", 150)
                            .coerceIn(50, 2000),
                        wifiSsid = obj.optString("wifiSsid").trim().trim('"')
                            .takeIf { it.isNotEmpty() },
                        contextReminderPolicy = ContextReminderPolicyEncoding.decode(obj.optString("contextReminderPolicy")),
                        bluetoothName = obj.optString("bluetoothName").trim()
                            .takeIf { it.isNotEmpty() },
                        personId = if (obj.isNull("personId")) null else obj.optLong("personId"),
                        assetId = if (obj.isNull("assetId")) null else obj.optLong("assetId"),
                        sharedListId = if (obj.isNull("sharedListId")) {
                            null
                        } else {
                            obj.optLong("sharedListId")
                        },
                        projectId = if (obj.isNull("projectId")) {
                            null
                        } else {
                            obj.optLong("projectId")
                        },
                        gtdStatus = GtdStatus.fromStorage(
                            obj.optString("gtdStatus", GtdStatus.INBOX.name),
                        ),
                        additionalPrerequisiteIds = obj.optJSONArray("additionalPrerequisiteIds")?.let { ids ->
                            (0 until ids.length()).map { ids.optLong(it) }.filter { it > 0 }.distinct()
                        }.orEmpty(),
                        blockedByTaskId = if (obj.isNull("blockedByTaskId")) {
                            null
                        } else {
                            obj.optLong("blockedByTaskId")
                        },
                        subtasks = obj.optJSONArray("subtasks").toSubTaskList(),
                        deletedAt = if (obj.isNull("deletedAt")) {
                            null
                        } else {
                            obj.optLong("deletedAt").takeIf { it > 0L }
                        },
                    ),
                )
            }
        }
    }

    private fun toJson(task: Task): JSONObject {
        return JSONObject()
            .put("id", task.id)
            .put("title", task.title)
            .put("description", task.description)
            .put("date", task.date?.toString() ?: JSONObject.NULL)
            .put("isCompleted", task.isCompleted)
            .put("isRepeating", task.isRepeating)
            .put("repeatInterval", task.repeatInterval)
            .put("repeatType", task.repeatType.name)
            .put("repeatOptions", RepeatOptionsStorage.encode(task.repeatOptions))
            .put("createdAt", task.createdAt)
            .put("notificationTime", task.notificationTime.toString())
            .put("planTime", task.planTime?.toString())
            .put("deadlineDate", task.deadlineDate?.toString())
            .put("allDayEventDays", task.allDayEventDays)
            .put("scheduleZoneId", task.scheduleZoneId)
            .put("icsEventKey", task.icsEventKey)
            .put("decisionNote", task.decisionNote?.let(DecisionNoteJson::toJson))
            .put("decisionSourceId", task.decisionSourceId)
            .put("workPartSourceId", task.workPartSourceId)
            .put("personCommitment", task.personCommitment?.name)
            .put("assetDateKind", task.assetDateKind?.name)
            .put("shoppingItem", task.shoppingItem?.let(ShoppingItemJson::encode))
            .put("sharedAssignment", task.sharedAssignment?.let(SharedTaskAssignmentJson::encode))
            .put("sharedRowReceivedAt", task.sharedRowReceivedAt)
            .put("sharedCompletion", task.sharedCompletion?.let(SharedCompletionJson::encode))
            .put("mutedPlanningSuggestion", task.mutedPlanningSuggestion)
            .put("hasNotification", task.hasNotification)
            .put(
                "remindBeforeOffsets",
                JSONArray().apply {
                    ReminderOffsets.normalize(task.remindBeforeOffsets).forEach { put(it) }
                },
            )
            .put("categoryId", task.categoryId)
            .put("isStarred", task.isStarred)
            .put("isPrivate", task.isPrivate)
            .put("isArchived", task.isArchived)
            .put("notebookId", task.notebookId)
            .put("isNotePinned", task.isNotePinned)
            .put("textRevisions", task.textRevisions.takeIf { it.isNotEmpty() }?.let(TextRevisionJson::encode))
            .put("manualOrder", task.manualOrder)
            .put("seriesId", task.seriesId)
            .put("kind", task.kind.name)
            .put("estimatedMinutes", task.estimatedMinutes)
            .put("loggedMinutes", task.loggedMinutes)
            .put("rescheduleCount", task.rescheduleCount)
            .put("habitTargetPerDay", task.habitTargetPerDay)
            .put("habitUnit", task.habitUnit)
            .put("habitPauses", HabitPauseEncoding.encode(task.habitPauses))
            .put("habitTargetPerWeek", task.habitTargetPerWeek)
            .put("isSkipped", task.isSkipped)
            .put("isMedication", task.isMedication)
            .put("doseLabel", task.doseLabel)
            .put("doseWindowMinutes", task.doseWindowMinutes)
            .put("contextTrigger", task.contextTrigger.name)
            .put("contextTag", task.contextTag)
            .put(
                "tags",
                JSONArray().apply {
                    TaskTagRules.normalizeList(task.tags).forEach { put(it) }
                },
            )
            .put("placeKey", task.placeKey)
            .put("placeLabel", task.placeLabel)
            .put("latitude", task.latitude)
            .put("longitude", task.longitude)
            .put("geofenceRadiusMeters", task.geofenceRadiusMeters)
            .put("wifiSsid", task.wifiSsid)
            .put("bluetoothName", task.bluetoothName)
            .put("contextReminderPolicy", ContextReminderPolicyEncoding.encode(task.contextReminderPolicy))
            .put("personId", task.personId)
            .put("assetId", task.assetId)
            .put("sharedListId", task.sharedListId)
            .put("projectId", task.projectId)
            .put("gtdStatus", task.gtdStatus.name)
            .put("blockedByTaskId", task.blockedByTaskId)
            .put("additionalPrerequisiteIds", JSONArray(task.additionalPrerequisiteIds))
            .put("deletedAt", task.deletedAt)
            .put(
                "subtasks",
                JSONArray().apply {
                    task.subtasks.forEach { subtask ->
                        put(
                            JSONObject()
                                .put("id", subtask.id)
                                .put("title", subtask.title)
                                .put("isCompleted", subtask.isCompleted),
                        )
                    }
                },
            )
    }
}

private fun JSONObject.parseIsStarred(): Boolean {
    val isStarred = if (has("isStarred")) optBoolean("isStarred", false) else null
    val priority = if (isStarred == null) optString("priority", "NONE") else null
    return BackupFieldParsers.resolveIsStarred(
        isStarred = isStarred,
        priority = priority,
        isPinned = optBoolean("isPinned", false),
    )
}

private fun JSONObject.parseRemindBeforeOffsets(): List<Int> {
    val array = optJSONArray("remindBeforeOffsets")
    if ((array != null) && (array.length() > 0)) {
        return ReminderOffsets.normalize(
            buildList {
                for (i in 0 until array.length()) {
                    add(array.getInt(i))
                }
            },
        )
    }
    return ReminderOffsets.fromLegacyMinutes(optInt("remindBeforeMinutes", 0))
}

private fun JSONArray?.toTagList(): List<String> {
    if (this == null) return emptyList()
    return TaskTagRules.normalizeList(
        buildList {
            for (i in 0 until length()) {
                add(optString(i))
            }
        },
    )
}

private fun JSONArray?.toSubTaskList(): List<SubTask> {
    if (this == null) return emptyList()
    return buildList {
        for (i in 0 until length()) {
            val obj = optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            if (title.isEmpty()) continue
            add(
                SubTask(
                    id = obj.optString("id").ifBlank {
                        UUID.randomUUID().toString()
                    },
                    title = title,
                    isCompleted = obj.optBoolean("isCompleted", false),
                ),
            )
        }
    }
}
