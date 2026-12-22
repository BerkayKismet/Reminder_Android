package com.example.lifeos.data.local

import androidx.room.TypeConverter
import com.example.lifeos.data.mapper.ProjectMilestoneJson
import com.example.lifeos.domain.model.ProjectMilestone
import com.example.lifeos.domain.model.AssetType
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.GoalStatus
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.SharedListMembership
import com.example.lifeos.domain.model.SubTask
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

class Converters {
    @TypeConverter
    fun fromProjectMilestones(value: List<ProjectMilestone>?): String? =
        value?.let { ProjectMilestoneJson.encode(it).toString() }

    @TypeConverter
    fun toProjectMilestones(value: String?): List<ProjectMilestone>? =
        value?.let { ProjectMilestoneJson.decode(JSONArray(it)) }

    @TypeConverter
    fun fromAssetType(type: AssetType?): String? = type?.name

    @TypeConverter
    fun toAssetType(value: String?): AssetType = AssetType.fromStorage(value)

    @TypeConverter
    fun fromLifeItemKind(kind: LifeItemKind?): String? = kind?.name

    @TypeConverter
    fun toLifeItemKind(value: String?): LifeItemKind = LifeItemKind.fromStorage(value)

    @TypeConverter
    fun fromContextTriggerType(type: ContextTriggerType?): String? = type?.name

    @TypeConverter
    fun toContextTriggerType(value: String?): ContextTriggerType =
        ContextTriggerType.fromStorage(value)

    @TypeConverter
    fun fromGtdStatus(status: GtdStatus?): String? = status?.name

    @TypeConverter
    fun toGtdStatus(value: String?): GtdStatus = GtdStatus.fromStorage(value)

    @TypeConverter
    fun fromProjectStatus(status: ProjectStatus?): String? = status?.name

    @TypeConverter
    fun toProjectStatus(value: String?): ProjectStatus = ProjectStatus.fromStorage(value)

    @TypeConverter
    fun fromGoalStatus(status: GoalStatus?): String? = status?.name

    @TypeConverter
    fun toGoalStatus(value: String?): GoalStatus = GoalStatus.fromStorage(value)

    @TypeConverter
    fun fromGoalPeriod(period: GoalPeriod?): String? = period?.name

    @TypeConverter
    fun toGoalPeriod(value: String?): GoalPeriod = GoalPeriod.fromStorage(value)

    @TypeConverter
    fun fromPlaceKind(kind: PlaceKind?): String? = kind?.name

    @TypeConverter
    fun toPlaceKind(value: String?): PlaceKind = PlaceKind.fromStorage(value)

    @TypeConverter
    fun fromSharedListMembership(value: SharedListMembership?): String? = value?.name

    @TypeConverter
    fun toSharedListMembership(value: String?): SharedListMembership =
        SharedListMembership.fromStorage(value)

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun toLocalDate(dateString: String?): LocalDate? = dateString?.let { LocalDate.parse(it) }

    @TypeConverter
    fun fromLocalTime(time: LocalTime?): String? = time?.toString()

    @TypeConverter
    fun toLocalTime(timeString: String?): LocalTime? = timeString?.let { LocalTime.parse(it) }

    @TypeConverter
    fun fromSubTasks(subtasks: List<SubTask>?): String {
        val array = JSONArray()
        subtasks.orEmpty().forEach { subtask ->
            array.put(
                JSONObject()
                    .put("id", subtask.id)
                    .put("title", subtask.title)
                    .put("isCompleted", subtask.isCompleted),
            )
        }
        return array.toString()
    }

    @TypeConverter
    fun toSubTasks(json: String?): List<SubTask> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val title = obj.optString("title").trim()
                    if (title.isEmpty()) continue
                    add(
                        SubTask(
                            id = obj.optString("id").ifBlank {
                                java.util.UUID.randomUUID().toString()
                            },
                            title = title,
                            isCompleted = obj.optBoolean("isCompleted", false),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromIntList(values: List<Int>?): String {
        val array = JSONArray()
        values.orEmpty().forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toIntList(json: String?): List<Int> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    add(array.getInt(i))
                }
            }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromStringList(values: List<String>?): String {
        val array = JSONArray()
        values.orEmpty().forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val value = array.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }
}
