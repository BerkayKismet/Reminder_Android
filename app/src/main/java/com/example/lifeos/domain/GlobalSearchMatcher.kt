package com.example.lifeos.domain

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task

/** Global arama / komut paleti eşleşmeleri (Faz H). */
data class GlobalSearchHit(
    val type: GlobalSearchHitType,
    val id: Long,
    val title: String,
    val subtitle: String? = null,
)

enum class GlobalSearchHitType {
    TASK,
    PERSON,
    ASSET,
    PROJECT,
    GOAL,
    CATEGORY,
    COMMAND,
}

data class CommandPaletteItem(
    val id: String,
    val title: String,
    val keywords: List<String> = emptyList(),
)

object GlobalSearchMatcher {
    fun matchTasks(
        query: String,
        tasks: Collection<Task>,
        peopleById: Map<Long, Person> = emptyMap(),
        assetsById: Map<Long, Asset> = emptyMap(),
        categoriesById: Map<Long, Category> = emptyMap(),
        limit: Int = 20,
    ): List<GlobalSearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return tasks.asSequence()
            .filter { !it.isArchived }
            .filter { task ->
                task.title.contains(q, ignoreCase = true) ||
                    task.description.contains(q, ignoreCase = true) ||
                    task.kind.name.contains(q, ignoreCase = true) ||
                    task.gtdStatus.name.contains(q, ignoreCase = true) ||
                    task.subtasks.any { it.title.contains(q, ignoreCase = true) } ||
                    (task.personId?.let { peopleById[it]?.displayName }?.contains(q, ignoreCase = true) == true) ||
                    (task.assetId?.let { assetsById[it]?.displayName }?.contains(q, ignoreCase = true) == true) ||
                    (categoriesById[task.categoryId]?.name?.contains(q, ignoreCase = true) == true)
            }
            .take(limit)
            .map { task ->
                GlobalSearchHit(
                    type = GlobalSearchHitType.TASK,
                    id = task.id,
                    title = task.title,
                    subtitle = task.kind.name,
                )
            }
            .toList()
    }

    fun matchPeople(
        query: String,
        people: Collection<Person>,
        limit: Int = 10,
    ): List<GlobalSearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return people.asSequence()
            .filter { !it.isArchived }
            .filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    (it.relationLabel?.contains(q, ignoreCase = true) == true)
            }
            .take(limit)
            .map {
                GlobalSearchHit(
                    type = GlobalSearchHitType.PERSON,
                    id = it.id,
                    title = it.displayName,
                    subtitle = it.relationLabel,
                )
            }
            .toList()
    }

    fun matchAssets(
        query: String,
        assets: Collection<Asset>,
        limit: Int = 10,
    ): List<GlobalSearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return assets.asSequence()
            .filter { !it.isArchived }
            .filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.assetType.name.contains(q, ignoreCase = true)
            }
            .take(limit)
            .map {
                GlobalSearchHit(
                    type = GlobalSearchHitType.ASSET,
                    id = it.id,
                    title = it.displayName,
                    subtitle = it.assetType.name,
                )
            }
            .toList()
    }

    fun matchProjects(
        query: String,
        projects: Collection<Project>,
        categoriesById: Map<Long, Category> = emptyMap(),
        limit: Int = 10,
    ): List<GlobalSearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return projects.asSequence()
            .filter { !it.isArchived }
            .filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.notes?.contains(q, ignoreCase = true) == true ||
                    categoriesById[it.categoryId]?.name?.contains(q, ignoreCase = true) == true
            }
            .take(limit)
            .map {
                GlobalSearchHit(
                    type = GlobalSearchHitType.PROJECT,
                    id = it.id,
                    title = it.title,
                    subtitle = categoriesById[it.categoryId]?.name,
                )
            }
            .toList()
    }

    fun matchGoals(
        query: String,
        goals: Collection<Goal>,
        categoriesById: Map<Long, Category> = emptyMap(),
        limit: Int = 10,
    ): List<GlobalSearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return goals.asSequence()
            .filter { !it.isArchived }
            .filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.notes?.contains(q, ignoreCase = true) == true ||
                    categoriesById[it.categoryId]?.name?.contains(q, ignoreCase = true) == true
            }
            .take(limit)
            .map {
                GlobalSearchHit(
                    type = GlobalSearchHitType.GOAL,
                    id = it.id,
                    title = it.title,
                    subtitle = categoriesById[it.categoryId]?.name,
                )
            }
            .toList()
    }

    fun matchCategories(
        query: String,
        categories: Collection<Category>,
        limit: Int = 8,
    ): List<GlobalSearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return categories.asSequence()
            .filter { it.name.contains(q, ignoreCase = true) }
            .take(limit)
            .map {
                GlobalSearchHit(
                    type = GlobalSearchHitType.CATEGORY,
                    id = it.id,
                    title = it.name,
                )
            }
            .toList()
    }

    fun matchCommands(
        query: String,
        commands: Collection<CommandPaletteItem>,
        limit: Int = 8,
    ): List<GlobalSearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return commands.asSequence()
            .filter { cmd ->
                cmd.title.contains(q, ignoreCase = true) ||
                    cmd.keywords.any { it.contains(q, ignoreCase = true) }
            }
            .take(limit)
            .map {
                GlobalSearchHit(
                    type = GlobalSearchHitType.COMMAND,
                    id = it.id.hashCode().toLong(),
                    title = it.title,
                    subtitle = it.id,
                )
            }
            .toList()
    }

    fun searchAll(
        query: String,
        tasks: Collection<Task>,
        people: Collection<Person>,
        assets: Collection<Asset>,
        projects: Collection<Project>,
        categories: Collection<Category>,
        goals: Collection<Goal> = emptyList(),
        commands: Collection<CommandPaletteItem> = emptyList(),
    ): List<GlobalSearchHit> {
        val categoriesById = categories.associateBy { it.id }
        val peopleById = people.associateBy { it.id }
        val assetsById = assets.associateBy { it.id }
        return matchCommands(query, commands) +
            matchTasks(query, tasks, peopleById, assetsById, categoriesById) +
            matchProjects(query, projects, categoriesById) +
            matchGoals(query, goals, categoriesById) +
            matchPeople(query, people) +
            matchAssets(query, assets) +
            matchCategories(query, categories)
    }
}

/** GTD: tarihli NEXT/WAITING = scheduled yüzeyi (ayrı enum yok). */
fun Task.isGtdScheduled(): Boolean =
    gtdStatus == GtdStatus.NEXT || gtdStatus == GtdStatus.WAITING
