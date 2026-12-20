package com.example.lifeos.domain

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task

/** Global arama / komut paleti eşleşmeleri (Faz H; T8 kapsam; T9 yazım toleransı). */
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
    PLACE,
    SHARED_LIST,
    SUBTASK,
    ATTACHMENT,
}

data class CommandPaletteItem(
    val id: String,
    val title: String,
    val keywords: List<String> = emptyList(),
)

object GlobalSearchMatcher {
    /** Arama ekranında ilk sayfa; kalanlar «Daha fazla» ile açılır (T8). */
    const val INITIAL_VISIBLE_HITS = 12

    fun matchTasks(
        query: String,
        tasks: Collection<Task>,
        peopleById: Map<Long, Person> = emptyMap(),
        assetsById: Map<Long, Asset> = emptyMap(),
        categoriesById: Map<Long, Category> = emptyMap(),
        sharedListsById: Map<Long, SharedList> = emptyMap(),
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedTasks(query, tasks, peopleById, assetsById, categoriesById, sharedListsById)
            .take(limit)
            .map { it.hit }

    fun matchSubtasks(
        query: String,
        tasks: Collection<Task>,
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedSubtasks(query, tasks).take(limit).map { it.hit }

    fun matchPeople(
        query: String,
        people: Collection<Person>,
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedPeople(query, people).take(limit).map { it.hit }

    fun matchAssets(
        query: String,
        assets: Collection<Asset>,
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedAssets(query, assets).take(limit).map { it.hit }

    fun matchProjects(
        query: String,
        projects: Collection<Project>,
        categoriesById: Map<Long, Category> = emptyMap(),
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedProjects(query, projects, categoriesById).take(limit).map { it.hit }

    fun matchGoals(
        query: String,
        goals: Collection<Goal>,
        categoriesById: Map<Long, Category> = emptyMap(),
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedGoals(query, goals, categoriesById).take(limit).map { it.hit }

    fun matchCategories(
        query: String,
        categories: Collection<Category>,
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedCategories(query, categories).take(limit).map { it.hit }

    fun matchPlaces(
        query: String,
        places: Collection<Place>,
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedPlaces(query, places).take(limit).map { it.hit }

    fun matchSharedLists(
        query: String,
        sharedLists: Collection<SharedList>,
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedSharedLists(query, sharedLists).take(limit).map { it.hit }

    fun matchAttachments(
        query: String,
        attachments: Collection<Attachment>,
        tasksById: Map<Long, Task> = emptyMap(),
        peopleById: Map<Long, Person> = emptyMap(),
        assetsById: Map<Long, Asset> = emptyMap(),
        projectsById: Map<Long, Project> = emptyMap(),
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedAttachments(
            query = query,
            attachments = attachments,
            tasksById = tasksById,
            peopleById = peopleById,
            assetsById = assetsById,
            projectsById = projectsById,
        ).take(limit).map { it.hit }

    fun matchCommands(
        query: String,
        commands: Collection<CommandPaletteItem>,
        limit: Int = Int.MAX_VALUE,
    ): List<GlobalSearchHit> =
        rankedCommands(query, commands).take(limit).map { it.hit }

    fun searchAll(
        query: String,
        tasks: Collection<Task>,
        people: Collection<Person>,
        assets: Collection<Asset>,
        projects: Collection<Project>,
        categories: Collection<Category>,
        goals: Collection<Goal> = emptyList(),
        places: Collection<Place> = emptyList(),
        sharedLists: Collection<SharedList> = emptyList(),
        attachments: Collection<Attachment> = emptyList(),
        commands: Collection<CommandPaletteItem> = emptyList(),
    ): List<GlobalSearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val categoriesById = categories.associateBy { it.id }
        val peopleById = people.associateBy { it.id }
        val assetsById = assets.associateBy { it.id }
        val sharedListsById = sharedLists.associateBy { it.id }
        val tasksById = tasks.associateBy { it.id }
        val projectsById = projects.associateBy { it.id }
        return (
            rankedCommands(q, commands) +
                rankedTasks(q, tasks, peopleById, assetsById, categoriesById, sharedListsById) +
                rankedSubtasks(q, tasks) +
                rankedProjects(q, projects, categoriesById) +
                rankedGoals(q, goals, categoriesById) +
                rankedPeople(q, people) +
                rankedAssets(q, assets) +
                rankedPlaces(q, places) +
                rankedSharedLists(q, sharedLists) +
                rankedAttachments(
                    query = q,
                    attachments = attachments,
                    tasksById = tasksById,
                    peopleById = peopleById,
                    assetsById = assetsById,
                    projectsById = projectsById,
                ) +
                rankedCategories(q, categories)
            )
            .sortedWith(rankedComparator)
            .map { it.hit }
    }

    private data class RankedHit(
        val hit: GlobalSearchHit,
        val quality: SearchTextRules.MatchQuality,
    )

    private val rankedComparator =
        compareBy<RankedHit> { it.quality.ordinal }
            .thenByDescending { it.hit.type == GlobalSearchHitType.COMMAND }
            .thenBy { it.hit.type.ordinal }
            .thenBy { it.hit.title.lowercase() }

    private fun rankedTasks(
        query: String,
        tasks: Collection<Task>,
        peopleById: Map<Long, Person>,
        assetsById: Map<Long, Asset>,
        categoriesById: Map<Long, Category>,
        sharedListsById: Map<Long, SharedList>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return tasks.mapNotNull { task ->
            if (task.isArchived) return@mapNotNull null
            val fields = buildList {
                add(task.title)
                add(task.description)
                add(task.kind.name)
                add(task.gtdStatus.name)
                task.placeLabel?.let(::add)
                task.placeKey?.let(::add)
                task.personId?.let { peopleById[it]?.displayName }?.let(::add)
                task.assetId?.let { assetsById[it]?.displayName }?.let(::add)
                task.sharedListId?.let { sharedListsById[it]?.displayName }?.let(::add)
                categoriesById[task.categoryId]?.name?.let(::add)
            }
            val quality = SearchTextRules.bestQuality(fields, q)
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.TASK,
                    id = task.id,
                    title = task.title,
                    subtitle = task.kind.name,
                ),
                quality = quality,
            )
        }
    }

    private fun rankedSubtasks(
        query: String,
        tasks: Collection<Task>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return tasks.flatMap { task ->
            if (task.isArchived) return@flatMap emptyList()
            task.subtasks.mapNotNull { subtask ->
                val quality = SearchTextRules.quality(subtask.title, q)
                if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
                RankedHit(
                    hit = GlobalSearchHit(
                        type = GlobalSearchHitType.SUBTASK,
                        id = task.id,
                        title = subtask.title,
                        subtitle = task.title,
                    ),
                    quality = quality,
                )
            }
        }
    }

    private fun rankedPeople(
        query: String,
        people: Collection<Person>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return people.mapNotNull {
            if (it.isArchived) return@mapNotNull null
            val quality = SearchTextRules.bestQuality(listOf(it.displayName, it.relationLabel), q)
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.PERSON,
                    id = it.id,
                    title = it.displayName,
                    subtitle = it.relationLabel,
                ),
                quality = quality,
            )
        }
    }

    private fun rankedAssets(
        query: String,
        assets: Collection<Asset>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return assets.mapNotNull {
            if (it.isArchived) return@mapNotNull null
            val quality = SearchTextRules.bestQuality(
                listOf(it.displayName, it.assetType.name),
                q,
            )
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.ASSET,
                    id = it.id,
                    title = it.displayName,
                    subtitle = it.assetType.name,
                ),
                quality = quality,
            )
        }
    }

    private fun rankedProjects(
        query: String,
        projects: Collection<Project>,
        categoriesById: Map<Long, Category>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return projects.mapNotNull {
            if (it.isArchived) return@mapNotNull null
            val quality = SearchTextRules.bestQuality(
                listOf(it.title, it.notes, categoriesById[it.categoryId]?.name),
                q,
            )
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.PROJECT,
                    id = it.id,
                    title = it.title,
                    subtitle = categoriesById[it.categoryId]?.name,
                ),
                quality = quality,
            )
        }
    }

    private fun rankedGoals(
        query: String,
        goals: Collection<Goal>,
        categoriesById: Map<Long, Category>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return goals.mapNotNull {
            if (it.isArchived) return@mapNotNull null
            val quality = SearchTextRules.bestQuality(
                listOf(it.title, it.notes, categoriesById[it.categoryId]?.name),
                q,
            )
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.GOAL,
                    id = it.id,
                    title = it.title,
                    subtitle = categoriesById[it.categoryId]?.name,
                ),
                quality = quality,
            )
        }
    }

    private fun rankedCategories(
        query: String,
        categories: Collection<Category>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return categories.mapNotNull {
            val quality = SearchTextRules.quality(it.name, q)
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.CATEGORY,
                    id = it.id,
                    title = it.name,
                ),
                quality = quality,
            )
        }
    }

    private fun rankedPlaces(
        query: String,
        places: Collection<Place>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return places.mapNotNull {
            if (it.isArchived) return@mapNotNull null
            val quality = SearchTextRules.bestQuality(
                listOf(it.label, it.key, it.kind.name),
                q,
            )
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.PLACE,
                    id = it.id,
                    title = it.label,
                    subtitle = it.key,
                ),
                quality = quality,
            )
        }
    }

    private fun rankedSharedLists(
        query: String,
        sharedLists: Collection<SharedList>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return sharedLists.mapNotNull {
            if (it.isArchived) return@mapNotNull null
            val quality = SearchTextRules.quality(it.displayName, q)
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.SHARED_LIST,
                    id = it.id,
                    title = it.displayName,
                ),
                quality = quality,
            )
        }
    }

    private fun rankedAttachments(
        query: String,
        attachments: Collection<Attachment>,
        tasksById: Map<Long, Task>,
        peopleById: Map<Long, Person>,
        assetsById: Map<Long, Asset>,
        projectsById: Map<Long, Project>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return attachments.mapNotNull { attachment ->
            val quality = SearchTextRules.quality(attachment.displayName, q)
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            val parentLabel = attachment.taskId?.let { tasksById[it]?.title }
                ?: attachment.personId?.let { peopleById[it]?.displayName }
                ?: attachment.assetId?.let { assetsById[it]?.displayName }
                ?: attachment.projectId?.let { projectsById[it]?.title }
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.ATTACHMENT,
                    id = attachment.id,
                    title = attachment.displayName,
                    subtitle = parentLabel,
                ),
                quality = quality,
            )
        }
    }

    private fun rankedCommands(
        query: String,
        commands: Collection<CommandPaletteItem>,
    ): List<RankedHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return commands.mapNotNull { cmd ->
            val quality = SearchTextRules.bestQuality(listOf(cmd.title) + cmd.keywords, q)
            if (quality == SearchTextRules.MatchQuality.NONE) return@mapNotNull null
            RankedHit(
                hit = GlobalSearchHit(
                    type = GlobalSearchHitType.COMMAND,
                    id = cmd.id.hashCode().toLong(),
                    title = cmd.title,
                    subtitle = cmd.id,
                ),
                quality = quality,
            )
        }
    }
}

/** GTD: tarihli NEXT/WAITING = scheduled yüzeyi (ayrı enum yok). */
fun Task.isGtdScheduled(): Boolean =
    date != null && (gtdStatus == GtdStatus.NEXT || gtdStatus == GtdStatus.WAITING)
