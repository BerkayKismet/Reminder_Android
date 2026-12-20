package com.example.lifeos.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.TaskTemplateRules
import com.example.lifeos.data.mapper.RepeatOptionsStorage
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.TaskTemplate
import com.example.lifeos.domain.repository.TaskTemplateRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.templateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "task_templates",
)

@Singleton
class DefaultTaskTemplateRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : TaskTemplateRepository {

    override val templatesFlow: Flow<List<TaskTemplate>> =
        context.templateDataStore.data.map { prefs ->
            currentTemplates(prefs)
        }

    override suspend fun saveTemplate(template: TaskTemplate) {
        context.templateDataStore.edit { prefs ->
            val current = currentTemplates(prefs)
            val toSave = template.copy(
                id = template.id.ifBlank { UUID.randomUUID().toString() },
                name = TaskTemplateRules.normalizeName(template.name) ?: return@edit,
                title = TaskTemplateRules.normalizeTitle(template.title) ?: return@edit,
                description = TaskTemplateRules.normalizeDescription(template.description),
                builtIn = false,
            )
            prefs[Keys.TEMPLATES_JSON] = encodeTemplates(
                TaskTemplateRules.upsert(current, toSave),
            )
        }
    }

    override suspend fun deleteTemplate(templateId: String) {
        // Yalnızca DataStore şablon listesi; Room görevlerine dokunulmaz (T11).
        context.templateDataStore.edit { prefs ->
            val current = currentTemplates(prefs)
            prefs[Keys.TEMPLATES_JSON] = encodeTemplates(
                TaskTemplateRules.remove(current, templateId),
            )
        }
    }

    override suspend fun replaceAll(templates: List<TaskTemplate>) {
        context.templateDataStore.edit { prefs ->
            prefs[Keys.TEMPLATES_JSON] = encodeTemplates(
                templates.take(TaskTemplateRules.MAX_TEMPLATES),
            )
        }
    }

    private fun currentTemplates(prefs: Preferences): List<TaskTemplate> {
        val raw = prefs[Keys.TEMPLATES_JSON]
        return if (raw.isNullOrBlank()) {
            DEFAULT_TEMPLATES
        } else {
            parseTemplates(raw).ifEmpty { DEFAULT_TEMPLATES }
        }
    }

    private fun parseTemplates(json: String): List<TaskTemplate> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val name = obj.optString("name").trim()
                    val title = obj.optString("title").trim()
                    if (name.isEmpty() || title.isEmpty()) continue
                    add(
                        TaskTemplate(
                            id = obj.optString("id").ifBlank {
                                UUID.randomUUID().toString()
                            },
                            name = name,
                            title = title,
                            description = obj.optString("description", ""),
                            isStarred = obj.parseIsStarred(),
                            categoryId = obj.optLong("categoryId", -1L)
                                .takeIf { it > 0L },
                            hasNotification = obj.optBoolean("hasNotification", true),
                            remindBeforeOffsets = ReminderOffsets.normalize(
                                obj.optJSONArray("remindBeforeOffsets").toIntList()
                                    .ifEmpty {
                                        listOf(obj.optInt("remindBeforeMinutes", 0))
                                    }
                            ),
                            isRepeating = obj.optBoolean("isRepeating", false),
                            repeatOptions = RepeatOptionsStorage.decode(obj.optString("repeatOptions")),
                            repeatType = runCatching {
                                RepeatType.valueOf(
                                    obj.optString("repeatType", RepeatType.NONE.name)
                                )
                            }.getOrDefault(RepeatType.NONE),
                            repeatInterval = obj.optInt("repeatInterval", 0),
                            subtaskTitles = obj.optJSONArray("subtaskTitles").toStringList(),
                            builtIn = obj.optBoolean("builtIn", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeTemplates(templates: List<TaskTemplate>): String {
        val array = JSONArray()
        templates.forEach { template ->
            array.put(
                JSONObject()
                    .put("id", template.id)
                    .put("name", template.name)
                    .put("title", template.title)
                    .put("description", template.description)
                    .put("isStarred", template.isStarred)
                    .put("categoryId", template.categoryId ?: -1L)
                    .put("hasNotification", template.hasNotification)
                    .put(
                        "remindBeforeOffsets",
                        JSONArray().apply {
                            ReminderOffsets.normalize(template.remindBeforeOffsets)
                                .forEach { put(it) }
                        }
                    )
                    .put("isRepeating", template.isRepeating)
                    .put("repeatType", template.repeatType.name)
                    .put("repeatOptions", RepeatOptionsStorage.encode(template.repeatOptions))
                    .put("repeatInterval", template.repeatInterval)
                    .put(
                        "subtaskTitles",
                        JSONArray().apply {
                            template.subtaskTitles.forEach { put(it) }
                        }
                    )
                    .put("builtIn", template.builtIn)
            )
        }
        return array.toString()
    }

    private fun JSONObject.parseIsStarred(): Boolean {
        if (has("isStarred")) {
            return optBoolean("isStarred", false)
        }
        return when (optString("priority", "NONE")) {
            "HIGH", "MEDIUM", "LOW" -> true
            else -> false
        }
    }

    private fun JSONArray?.toIntList(): List<Int> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                add(getInt(i))
            }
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

    private object Keys {
        val TEMPLATES_JSON = stringPreferencesKey("templates_json")
    }

    companion object {
        val DEFAULT_TEMPLATES: List<TaskTemplate> = listOf(
            TaskTemplate(
                id = "builtin_meeting",
                name = "Toplantı",
                title = "Toplantı",
                description = "Gündem ve notlar",
                isStarred = true,
                hasNotification = true,
                remindBeforeOffsets = listOf(15, 0),
                subtaskTitles = listOf("Gündem hazırla", "Not al"),
                builtIn = true
            ),
            TaskTemplate(
                id = "builtin_shopping",
                name = "Alışveriş",
                title = "Alışveriş",
                description = "",
                isStarred = false,
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                subtaskTitles = listOf("Listeyi kontrol et"),
                builtIn = true
            ),
            TaskTemplate(
                id = "builtin_medicine",
                name = "İlaç",
                title = "İlaç hatırlatması",
                description = "Hatırlatma yardımcısı — tıbbi tavsiye değildir",
                isStarred = true,
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                isRepeating = true,
                repeatType = RepeatType.DAILY,
                repeatInterval = 1,
                builtIn = true
            )
        )
    }
}
