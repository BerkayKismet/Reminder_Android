package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.ProjectMilestone
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

internal object ProjectMilestoneJson {
    fun encode(milestones: List<ProjectMilestone>): JSONArray = JSONArray().apply {
        milestones.forEach { milestone ->
            put(
                JSONObject()
                    .put("id", milestone.id)
                    .put("title", milestone.title)
                    .put("date", milestone.date.toString())
                    .put("taskIds", JSONArray(milestone.taskIds)),
            )
        }
    }

    fun decode(array: JSONArray?): List<ProjectMilestone> = buildList {
        if (array == null) return@buildList
        for (index in 0 until array.length()) {
            val value = array.getJSONObject(index)
            val taskIds = value.optJSONArray("taskIds")
            add(
                ProjectMilestone(
                    id = value.getString("id"),
                    title = value.getString("title"),
                    date = LocalDate.parse(value.getString("date")),
                    taskIds = taskIds?.let { ids -> List(ids.length(), ids::getLong) }.orEmpty(),
                ),
            )
        }
    }
}
