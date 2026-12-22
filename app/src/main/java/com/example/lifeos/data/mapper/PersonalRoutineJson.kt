package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.PersonalRoutine
import com.example.lifeos.domain.model.PersonalRoutineStep
import com.example.lifeos.domain.model.RoutineStepOutcome
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

internal object PersonalRoutineJson {
    fun encode(routine: PersonalRoutine): JSONObject = JSONObject()
        .put("id", routine.id)
        .put("name", routine.name)
        .put("steps", JSONArray().apply {
            routine.steps.forEach { step ->
                put(JSONObject().put("title", step.title).put("minutes", step.minutes))
            }
        })
        .put("progressDate", routine.progressDate?.toString())
        .put("outcomes", JSONArray(routine.outcomes.map { it.name }))

    fun decode(json: JSONObject): PersonalRoutine {
        val steps = json.getJSONArray("steps")
        val outcomes = json.getJSONArray("outcomes")
        return PersonalRoutine(
            id = json.getLong("id"),
            name = json.getString("name"),
            steps = List(steps.length()) { index ->
                val step = steps.getJSONObject(index)
                PersonalRoutineStep(step.getString("title"), step.getInt("minutes"))
            },
            progressDate = json.optString("progressDate").takeIf { it.isNotEmpty() }?.let(LocalDate::parse),
            outcomes = List(outcomes.length()) { index ->
                RoutineStepOutcome.valueOf(outcomes.getString(index))
            },
        )
    }

    fun encodeAll(routines: List<PersonalRoutine>): JSONArray = JSONArray(routines.map(::encode))

    fun decodeAll(routines: JSONArray?): List<PersonalRoutine> =
        if (routines == null) emptyList()
        else List(routines.length()) { index ->
            decode(routines.getJSONObject(index)).also { require(it.id > 0) }
        }.also { entries -> require(entries.distinctBy { it.id }.size == entries.size) }
}
