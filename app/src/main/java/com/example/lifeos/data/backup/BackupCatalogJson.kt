package com.example.lifeos.data.backup

import com.example.lifeos.data.mapper.GoalProgressJson
import com.example.lifeos.data.mapper.PersonContactJson
import com.example.lifeos.data.mapper.PersonDetailsJson
import com.example.lifeos.domain.InventoryBoxLabel
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.data.mapper.AssetMaintenanceJson
import com.example.lifeos.domain.model.AssetType
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.GoalStatus
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SharedListMembership
import java.time.LocalDate
import com.example.lifeos.data.mapper.ProjectMilestoneJson
import com.example.lifeos.data.mapper.SharedListAccessJson
import com.example.lifeos.data.mapper.SharedListRevisionJson
import org.json.JSONArray
import org.json.JSONObject

internal object BackupCatalogJson {
    fun categoriesToJson(categories: List<Category>): JSONArray =
        categories.toBackupJsonArray(::categoryToJson)

    fun peopleToJson(people: List<Person>): JSONArray =
        people.toBackupJsonArray(::personToJson)

    fun assetsToJson(assets: List<Asset>): JSONArray =
        assets.toBackupJsonArray(::assetToJson)

    fun sharedListsToJson(lists: List<SharedList>): JSONArray =
        lists.toBackupJsonArray(::sharedListToJson)

    fun projectsToJson(projects: List<Project>): JSONArray =
        projects.toBackupJsonArray(::projectToJson)

    fun placesToJson(places: List<Place>): JSONArray =
        places.toBackupJsonArray(::placeToJson)

    fun goalsToJson(goals: List<Goal>): JSONArray =
        goals.toBackupJsonArray(::goalToJson)

    fun categoriesFrom(array: JSONArray): List<Category> {
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    Category(
                        id = obj.getLong("id"),
                        name = obj.getString("name"),
                        color = obj.getLong("color"),
                        icon = obj.optString("icon", "\uD83D\uDCCB"),
                    ),
                )
            }
        }
    }

    fun peopleFrom(array: JSONArray?): List<Person> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("displayName").trim()
                if (name.isEmpty()) continue
                add(
                    Person(
                        id = obj.optLong("id", 0L),
                        displayName = name,
                        relationLabel = obj.optString("relationLabel").trim()
                            .takeIf { it.isNotEmpty() },
                        birthday = obj.optLocalDate("birthday"),
                        specialDays = PersonDetailsJson.decodeDays(obj.optJSONArray("specialDays")),
                        privateGiftIdeas = PersonDetailsJson.decodeGifts(obj.optJSONArray("privateGiftIdeas")),
                        notes = obj.optString("notes").trim().takeIf { it.isNotEmpty() },
                        lastContactAt = obj.optLocalDate("lastContactAt"),
                        contactHistory = PersonContactJson.decode(obj.optJSONArray("contactHistory")),
                        preferredContactEveryDays = obj.optIntOrNull("preferredContactEveryDays")
                            ?.takeIf { it > 0 },
                        contactsLookupKey = obj.optString("contactsLookupKey").trim()
                            .takeIf { it.isNotEmpty() },
                        importBatchId = obj.optString("importBatchId").trim()
                            .takeIf { it.isNotEmpty() },
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        isArchived = obj.optBoolean("isArchived", false),
                    ),
                )
            }
        }
    }

    fun assetsFrom(array: JSONArray?): List<Asset> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("displayName").trim()
                if (name.isEmpty()) continue
                add(
                    Asset(
                        id = obj.optLong("id", 0L),
                        displayName = name,
                        roomName = (obj.opt("roomName") as? String)?.trim()?.takeIf { it.isNotEmpty() },
                        boxName = (obj.opt("boxName") as? String)?.trim()?.takeIf { it.isNotEmpty() },
                        serialNumber = (obj.opt("serialNumber") as? String)?.trim()?.takeIf { it.isNotEmpty() },
                        boxLabelId = (obj.opt("boxLabelId") as? String)?.takeIf(InventoryBoxLabel::isValidId),
                        assetType = AssetType.fromStorage(
                            obj.optString("assetType", AssetType.OTHER.name),
                        ),
                        notes = obj.optString("notes").trim().takeIf { it.isNotEmpty() },
                        nextMaintenanceAt = obj.optLocalDate("nextMaintenanceAt"),
                        purchaseDate = obj.optLocalDate("purchaseDate"),
                        maintenance = AssetMaintenanceJson.decode(obj.optJSONObject("maintenance")),
                        maintenanceEveryDays = obj.optIntOrNull("maintenanceEveryDays")
                            ?.takeIf { it > 0 },
                        categoryId = if (obj.isNull("categoryId")) {
                            null
                        } else {
                            obj.optLong("categoryId")
                        },
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        isArchived = obj.optBoolean("isArchived", false),
                    ),
                )
            }
        }
    }

    fun sharedListsFrom(array: JSONArray?): List<SharedList> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("displayName").trim()
                val code = obj.optString("inviteCode").trim().uppercase()
                if (name.isEmpty() || code.isEmpty()) continue
                add(
                    SharedList(
                        id = obj.optLong("id", 0L),
                        displayName = name,
                        inviteCode = code,
                        membership = SharedListMembership.fromStorage(
                            obj.optString("membership", SharedListMembership.OWNER.name),
                        ),
                        sourcePackageId = obj.optString("sourcePackageId").takeIf { it.isNotBlank() },
                        sharingId = obj.optString("sharingId").takeIf { it.isNotBlank() },
                        trackedRows = SharedListRevisionJson.decodeTracked(obj.optJSONArray("trackedRows")),
                        sharingPaused = obj.optBoolean("sharingPaused"),
                        revokedPackageIds = SharedListAccessJson.decode(obj.optJSONArray("revokedPackageIds")),
                        inviteExpiresAtEpochMs = obj.optLong("inviteExpiresAtEpochMs", 0L)
                            .takeIf { it > 0L },
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        isArchived = obj.optBoolean("isArchived", false),
                    ),
                )
            }
        }
    }

    fun projectsFrom(array: JSONArray?): List<Project> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isEmpty()) continue
                add(
                    Project(
                        id = obj.optLong("id", 0L),
                        title = title,
                        categoryId = obj.optLong("categoryId", 0L),
                        status = ProjectStatus.fromStorage(
                            obj.optString("status", ProjectStatus.ACTIVE.name),
                        ),
                        targetDate = obj.optLocalDate("targetDate"),
                        milestones = ProjectMilestoneJson.decode(obj.optJSONArray("milestones")),
                        notes = obj.optString("notes").trim().takeIf { it.isNotEmpty() },
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        isArchived = obj.optBoolean("isArchived", false),
                    ),
                )
            }
        }
    }

    fun placesFrom(array: JSONArray?): List<Place> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val key = obj.optString("key").trim()
                val label = obj.optString("label").trim()
                if (key.isEmpty() || label.isEmpty()) continue
                add(
                    Place(
                        id = obj.optLong("id", 0L),
                        key = key,
                        label = label,
                        kind = PlaceKind.fromStorage(
                            obj.optString("kind", PlaceKind.CUSTOM.name),
                        ),
                        latitude = if (obj.isNull("latitude")) null else obj.optDouble("latitude"),
                        longitude = if (obj.isNull("longitude")) {
                            null
                        } else {
                            obj.optDouble("longitude")
                        },
                        radiusMeters = obj.optInt("radiusMeters", 150).coerceIn(50, 2000),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        isArchived = obj.optBoolean("isArchived", false),
                    ),
                )
            }
        }
    }

    fun goalsFrom(array: JSONArray?): List<Goal> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isEmpty()) continue
                val startDate = obj.optLocalDate("startDate") ?: LocalDate.now()
                add(
                    Goal(
                        id = obj.optLong("id", 0L),
                        title = title,
                        categoryId = obj.optLong("categoryId", 0L),
                        projectId = if (obj.isNull("projectId")) null else obj.optLong("projectId"),
                        linkedHabitId = if (obj.isNull("linkedHabitId")) {
                            null
                        } else {
                            obj.optLong("linkedHabitId")
                        },
                        metricTarget = obj.optInt("metricTarget", 0).coerceAtLeast(0),
                        metricUnit = obj.optString("metricUnit").trim()
                            .takeIf { it.isNotEmpty() },
                        currentValue = obj.optInt("currentValue", 0).coerceAtLeast(0),
                        period = GoalPeriod.fromStorage(
                            obj.optString("period", GoalPeriod.MONTHLY.name),
                        ),
                        startDate = startDate,
                        endDate = obj.optLocalDate("endDate"),
                        progressHistory = GoalProgressJson.decode(
                            if (obj.has("progressHistory")) obj.getJSONArray("progressHistory") else null,
                        ),
                        status = GoalStatus.fromStorage(
                            obj.optString("status", GoalStatus.ACTIVE.name),
                        ),
                        notes = obj.optString("notes").trim().takeIf { it.isNotEmpty() },
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        isArchived = obj.optBoolean("isArchived", false),
                    ),
                )
            }
        }
    }

    private fun categoryToJson(category: Category): JSONObject {
        return JSONObject()
            .put("id", category.id)
            .put("name", category.name)
            .put("color", category.color)
            .put("icon", category.icon)
    }

    private fun personToJson(person: Person): JSONObject {
        return JSONObject()
            .put("id", person.id)
            .put("displayName", person.displayName)
            .put("relationLabel", person.relationLabel)
            .put("birthday", person.birthday?.toString())
            .put("specialDays", PersonDetailsJson.encodeDays(person.specialDays))
            .put("privateGiftIdeas", PersonDetailsJson.encodeGifts(person.privateGiftIdeas))
            .put("notes", person.notes)
            .put("lastContactAt", person.lastContactAt?.toString())
            .put("contactHistory", PersonContactJson.encode(person.contactHistory))
            .put("preferredContactEveryDays", person.preferredContactEveryDays)
            .put("contactsLookupKey", person.contactsLookupKey)
            .put("importBatchId", person.importBatchId)
            .put("createdAt", person.createdAt)
            .put("isArchived", person.isArchived)
    }

    private fun sharedListToJson(list: SharedList): JSONObject {
        return JSONObject()
            .put("id", list.id)
            .put("displayName", list.displayName)
            .put("inviteCode", list.inviteCode)
            .put("sourcePackageId", list.sourcePackageId)
            .put("sharingId", list.sharingId)
            .put("trackedRows", list.sharingId?.let { SharedListRevisionJson.encodeTracked(list.trackedRows) })
            .put("sharingPaused", list.sharingPaused)
            .put("revokedPackageIds", JSONArray(list.revokedPackageIds))
            .put("membership", list.membership.name)
            .put("inviteExpiresAtEpochMs", list.inviteExpiresAtEpochMs)
            .put("createdAt", list.createdAt)
            .put("isArchived", list.isArchived)
    }

    private fun projectToJson(project: Project): JSONObject {
        return JSONObject()
            .put("id", project.id)
            .put("title", project.title)
            .put("categoryId", project.categoryId)
            .put("status", project.status.name)
            .put("targetDate", project.targetDate?.toString())
            .put("milestones", ProjectMilestoneJson.encode(project.milestones))
            .put("notes", project.notes)
            .put("createdAt", project.createdAt)
            .put("isArchived", project.isArchived)
    }

    private fun placeToJson(place: Place): JSONObject {
        return JSONObject()
            .put("id", place.id)
            .put("key", place.key)
            .put("label", place.label)
            .put("kind", place.kind.name)
            .put("latitude", place.latitude)
            .put("longitude", place.longitude)
            .put("radiusMeters", place.radiusMeters)
            .put("createdAt", place.createdAt)
            .put("isArchived", place.isArchived)
    }

    private fun goalToJson(goal: Goal): JSONObject {
        return JSONObject()
            .put("id", goal.id)
            .put("title", goal.title)
            .put("categoryId", goal.categoryId)
            .put("projectId", goal.projectId)
            .put("linkedHabitId", goal.linkedHabitId)
            .put("metricTarget", goal.metricTarget)
            .put("metricUnit", goal.metricUnit)
            .put("currentValue", goal.currentValue)
            .put("period", goal.period.name)
            .put("startDate", goal.startDate.toString())
            .put("endDate", goal.endDate?.toString())
            .put("status", goal.status.name)
            .put("notes", goal.notes)
            .put("createdAt", goal.createdAt)
            .put("isArchived", goal.isArchived)
            .put("progressHistory", GoalProgressJson.encode(goal.progressHistory))
    }

    private fun assetToJson(asset: Asset): JSONObject {
        return JSONObject()
            .put("id", asset.id)
            .put("displayName", asset.displayName)
            .put("assetType", asset.assetType.name)
            .put("notes", asset.notes)
            .put("nextMaintenanceAt", asset.nextMaintenanceAt?.toString())
            .put("maintenanceEveryDays", asset.maintenanceEveryDays)
            .put("categoryId", asset.categoryId)
            .put("createdAt", asset.createdAt)
            .put("isArchived", asset.isArchived)
            .put("roomName", asset.roomName)
            .put("boxName", asset.boxName)
            .put("serialNumber", asset.serialNumber)
            .put("boxLabelId", asset.boxLabelId)
            .put("purchaseDate", asset.purchaseDate?.toString())
            .put("maintenance", AssetMaintenanceJson.encode(asset.maintenance))
    }
}
