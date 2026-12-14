package com.example.lifeos.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.lifeos.domain.SavedViewRules
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.SavedView
import com.example.lifeos.domain.repository.SavedViewRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.savedViewDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "saved_views",
)

@Singleton
class DefaultSavedViewRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : SavedViewRepository {

    override val viewsFlow: Flow<List<SavedView>> =
        context.savedViewDataStore.data.map { prefs ->
            val raw = prefs[Keys.VIEWS_JSON]
            if (raw.isNullOrBlank()) emptyList() else parseViews(raw)
        }

    override suspend fun saveView(view: SavedView) {
        context.savedViewDataStore.edit { prefs ->
            val current = prefs[Keys.VIEWS_JSON]
                ?.let(::parseViews)
                ?.toMutableList()
                ?: mutableListOf()
            val normalized = SavedViewRules.capture(
                name = view.name,
                categoryIds = view.categoryIds,
                tags = view.tags,
                projectId = view.projectId,
                gtdStatus = view.gtdStatus,
                showStarredOnly = view.showStarredOnly,
                showArchivedOnly = view.showArchivedOnly,
                openOnly = view.openOnly,
                placeKey = view.placeKey,
                maxEstimatedMinutes = view.maxEstimatedMinutes,
                itemKind = view.itemKind,
                id = view.id.ifBlank { UUID.randomUUID().toString() },
            ) ?: return@edit
            val next = SavedViewRules.upsert(current, normalized)
            prefs[Keys.VIEWS_JSON] = encodeViews(next)
        }
    }

    override suspend fun deleteView(viewId: String) {
        context.savedViewDataStore.edit { prefs ->
            val current = prefs[Keys.VIEWS_JSON]?.let(::parseViews).orEmpty()
            prefs[Keys.VIEWS_JSON] = encodeViews(SavedViewRules.remove(current, viewId))
        }
    }

    private fun parseViews(json: String): List<SavedView> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) continue
                    val tags = obj.optJSONArray("tags").toStringList()
                    val categoryIds = obj.optJSONArray("categoryIds").toLongSet()
                    val captured = SavedViewRules.capture(
                        name = name,
                        categoryIds = categoryIds,
                        tags = tags,
                        projectId = obj.optLong("projectId", -1L).takeIf { it > 0L },
                        gtdStatus = obj.optString("gtdStatus").toGtdOrNull(),
                        showStarredOnly = obj.optBoolean("showStarredOnly", false),
                        showArchivedOnly = obj.optBoolean("showArchivedOnly", false),
                        openOnly = obj.optBoolean("openOnly", false),
                        placeKey = obj.optString("placeKey").trim().takeIf { it.isNotEmpty() },
                        maxEstimatedMinutes = obj.optInt("maxEstimatedMinutes", 0)
                            .takeIf { it > 0 },
                        itemKind = obj.optString("itemKind").toKindOrNull(),
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    ) ?: continue
                    add(captured)
                }
            }.take(SavedViewRules.MAX_VIEWS)
        }.getOrDefault(emptyList())
    }

    private fun encodeViews(views: List<SavedView>): String {
        val array = JSONArray()
        views.forEach { view ->
            array.put(
                JSONObject()
                    .put("id", view.id)
                    .put("name", view.name)
                    .put(
                        "categoryIds",
                        JSONArray().apply { view.categoryIds.forEach { put(it) } },
                    )
                    .put(
                        "tags",
                        JSONArray().apply {
                            TaskTagRules.normalizeList(view.tags.toList()).forEach { put(it) }
                        },
                    )
                    .put("projectId", view.projectId ?: -1L)
                    .put("gtdStatus", view.gtdStatus?.name)
                    .put("showStarredOnly", view.showStarredOnly)
                    .put("showArchivedOnly", view.showArchivedOnly)
                    .put("openOnly", view.openOnly)
                    .put("placeKey", view.placeKey)
                    .put("maxEstimatedMinutes", view.maxEstimatedMinutes)
                    .put("itemKind", view.itemKind?.name),
            )
        }
        return array.toString()
    }

    private fun String.toGtdOrNull(): GtdStatus? =
        runCatching { GtdStatus.valueOf(this) }.getOrNull()

    private fun String.toKindOrNull(): LifeItemKind? =
        runCatching { LifeItemKind.valueOf(this) }.getOrNull()

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val value = optString(i).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }

    private fun JSONArray?.toLongSet(): Set<Long> {
        if (this == null) return emptySet()
        return buildSet {
            for (i in 0 until length()) {
                val value = optLong(i, -1L)
                if (value > 0L) add(value)
            }
        }
    }

    private object Keys {
        val VIEWS_JSON = stringPreferencesKey("views_json")
    }
}
