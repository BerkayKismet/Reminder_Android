package com.example.lifeos.domain.backup

import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.DecisionNote
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind
import com.example.lifeos.domain.model.Notebook
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.model.prerequisiteIds

/**
 * Yedekten seçilen kayıtların cihaza nasıl ekleneceğini hesaplar.
 *
 * Aynı kimlik silinip yeniden kullanılmış olabilir. Bu yüzden seçim dışındaki bir kayda bağ,
 * yalnızca kimlik ve oluşturulma zamanı birlikte eşleşirse korunur, aksi halde kaldırılır.
 */
object BackupRecoveryPlanner {
    fun records(backup: RecoveryData): List<RecoverableRecord> = buildList {
        backup.projects.filter { it.id > 0 }.sortedBy { it.title }.forEach {
            add(RecoverableRecord(RecoveryRecordKey(RecoveryRecordKind.PROJECT, it.id), it.title))
        }
        backup.tasks
            .filter { it.id > 0 && !it.isInTrash && !it.isSkipped }
            .sortedWith(compareBy<Task> { it.id != it.seriesId }.thenBy { it.date }.thenBy { it.id })
            .distinctBy { it.seriesKey }
            .sortedBy { it.title }
            .forEach {
                add(
                    RecoverableRecord(
                        key = RecoveryRecordKey(RecoveryRecordKind.ITEM, it.id),
                        title = it.title,
                        itemKind = it.kind,
                        date = it.date,
                        isPrivate = it.isPrivate,
                    ),
                )
            }
        backup.people.filter { it.id > 0 }.sortedBy { it.displayName }.forEach {
            add(RecoverableRecord(RecoveryRecordKey(RecoveryRecordKind.PERSON, it.id), it.displayName))
        }
        backup.assets.filter { it.id > 0 }.sortedBy { it.displayName }.forEach {
            add(RecoverableRecord(RecoveryRecordKey(RecoveryRecordKind.ASSET, it.id), it.displayName))
        }
    }

    fun preview(
        backup: RecoveryData,
        local: RecoveryData,
        selection: Set<RecoveryRecordKey>,
    ): RecoveryPreview = RecoveryPreview(
        selection = selection,
        conflicts = conflicts(selectedRecords(backup, selection), local),
        copyOutcome = plan(backup, local, selection, RecoveryConflictPolicy.CREATE_COPY).outcome,
        keepOutcome = plan(backup, local, selection, RecoveryConflictPolicy.KEEP_EXISTING).outcome,
    )

    fun plan(
        backup: RecoveryData,
        local: RecoveryData,
        selection: Set<RecoveryRecordKey>,
        policy: RecoveryConflictPolicy,
    ): RecoveryPlan {
        val selected = selectedRecords(backup, selection)
        val people = References(
            assignIds(selected.people, backup.people, local.people, policy, Person::id),
            sameRecords(backup.people, local.people, Person::id, Person::createdAt),
        )
        val assets = References(
            assignIds(selected.assets, backup.assets, local.assets, policy, Asset::id),
            sameRecords(backup.assets, local.assets, Asset::id, Asset::createdAt),
        )
        val projects = References(
            assignIds(selected.projects, backup.projects, local.projects, policy, Project::id),
            sameRecords(backup.projects, local.projects, Project::id, Project::createdAt),
        )
        val sameTasks = sameRecords(backup.tasks, local.tasks, Task::id, Task::createdAt)
        val tasks = References(assignTaskIds(selected.tasks, backup, local, sameTasks, policy), sameTasks)
        val categories = CategoryResolver(backup.categories, local.categories)
        val notebooks = NotebookResolver(backup.notebooks, local.notebooks)

        val newProjects = selected.projects.mapNotNull { project ->
            val id = projects.added[project.id] ?: return@mapNotNull null
            project.copy(
                id = id,
                categoryId = categories.required(project.categoryId),
                milestones = project.milestones.map { milestone ->
                    milestone.copy(taskIds = milestone.taskIds.mapNotNull(tasks.added::get))
                },
            )
        }
        val lookupKeys = local.people.mapNotNull { it.contactsLookupKey }.toSet()
        val newPeople = selected.people.mapNotNull { person ->
            val id = people.added[person.id] ?: return@mapNotNull null
            // Eski rehber aktarımını geri almak kurtarılan kişiyi silmemeli.
            person.copy(
                id = id,
                importBatchId = null,
                contactsLookupKey = person.contactsLookupKey?.takeIf { it !in lookupKeys },
            )
        }
        val newAssets = selected.assets.mapNotNull { asset ->
            val id = assets.added[asset.id] ?: return@mapNotNull null
            asset.copy(
                id = id,
                categoryId = asset.categoryId?.let(categories::optional),
                boxLabelId = asset.recoveredBoxLabel(local.assets),
                // Bakım işi seçilmemiş olabilir; sonraki düzenleme yeniden açabilsin.
                maintenance = asset.maintenance.copy(openedCycle = null),
            )
        }
        val eventKeys = local.tasks.mapNotNull { it.icsEventKey }.toSet()
        val localTasks = local.tasks.associateBy { it.id }
        val newTasks = selected.tasks.mapNotNull { task ->
            val id = tasks.added[task.id] ?: return@mapNotNull null
            fun prerequisite(previousId: Long): Long? =
                tasks.resolve(previousId)?.takeUnless { target -> localTasks.dependsOn(target, id) }
            task.copy(
                id = id,
                categoryId = categories.required(task.categoryId),
                personId = people.resolve(task.personId),
                assetId = assets.resolve(task.assetId),
                projectId = projects.resolve(task.projectId),
                blockedByTaskId = task.blockedByTaskId?.let(::prerequisite),
                additionalPrerequisiteIds = task.additionalPrerequisiteIds.mapNotNull(::prerequisite),
                decisionSourceId = tasks.resolve(task.decisionSourceId),
                workPartSourceId = tasks.resolve(task.workPartSourceId),
                decisionNote = task.decisionNote?.relinked(tasks),
                notebookId = task.notebookId?.let(notebooks::optional),
                icsEventKey = task.icsEventKey?.takeIf { it !in eventKeys },
                repeatOptions = task.repeatOptions.copy(
                    completionSuccessorId = tasks.resolve(task.repeatOptions.completionSuccessorId),
                ),
                // Kurtarma, kaydı kendiliğinden yeniden paylaşmaz.
                sharedListId = null,
                sharedAssignment = null,
                sharedRowReceivedAt = null,
                sharedCompletion = null,
                shoppingItem = null,
            ).withSeries(task.seriesId, tasks.resolve(task.seriesId))
        }

        val links = backup.noteLinks.mapNotNull { link ->
            val targets = when (link.kind) {
                NoteLinkKind.PERSON -> people
                NoteLinkKind.PROJECT -> projects
                NoteLinkKind.ASSET -> assets
                NoteLinkKind.TASK, NoteLinkKind.NOTE -> tasks
            }
            if (link.noteId !in tasks.added && link.targetId !in targets.added) return@mapNotNull null
            val noteId = tasks.resolve(link.noteId) ?: return@mapNotNull null
            val targetId = targets.resolve(link.targetId) ?: return@mapNotNull null
            NoteLink.between(noteId, link.kind, targetId).copy(subtaskId = link.subtaskId)
        }.distinct()

        var missingAttachments = 0
        val attachments = backup.attachments.mapIndexedNotNull { index, source ->
            val planned = source.attachment.ownedBy(tasks, people, assets, projects)
                ?: return@mapIndexedNotNull null
            if (!source.hasContent) {
                missingAttachments++
                return@mapIndexedNotNull null
            }
            PlannedAttachment(index, planned)
        }

        return RecoveryPlan(
            categories = categories.added,
            notebooks = notebooks.added,
            people = newPeople,
            assets = newAssets,
            projects = newProjects,
            tasks = newTasks,
            habitLogs = backup.habitLogs.mapNotNull { log ->
                tasks.added[log.habitId]?.let { log.copy(id = 0, habitId = it) }
            },
            noteLinks = links,
            attachments = attachments,
            outcome = RecoveryOutcome(
                recordCount = newProjects.size + newPeople.size + newAssets.size +
                    newTasks.filter { !it.isSkipped && !it.isInTrash }.distinctBy { it.seriesKey }.size,
                attachmentCount = attachments.size,
                missingAttachmentCount = missingAttachments,
            ),
        )
    }

    /** Projeyle görevleri, tekrarlayan kayıtla serinin tüm satırları birlikte seçilir. */
    private fun selectedRecords(backup: RecoveryData, selection: Set<RecoveryRecordKey>): RecoveryData {
        fun ids(kind: RecoveryRecordKind) = selection.filter { it.kind == kind }.map { it.id }.toSet()
        val projectIds = ids(RecoveryRecordKind.PROJECT)
        val itemIds = ids(RecoveryRecordKind.ITEM)
        val personIds = ids(RecoveryRecordKind.PERSON)
        val assetIds = ids(RecoveryRecordKind.ASSET)
        val direct = backup.tasks.filter {
            it.id > 0 && (it.id in itemIds || (it.projectId in projectIds && !it.isInTrash))
        }
        val directIds = direct.map { it.id }.toSet()
        val seriesIds = direct.mapNotNull { it.seriesId }.toSet()
        return RecoveryData(
            projects = backup.projects.filter { it.id in projectIds },
            people = backup.people.filter { it.id in personIds },
            assets = backup.assets.filter { it.id in assetIds },
            tasks = backup.tasks.filter { it.id in directIds || (it.id > 0 && it.seriesId in seriesIds) },
        )
    }

    private fun conflicts(selected: RecoveryData, local: RecoveryData): List<RecoveryConflict> = buildList {
        val localProjects = local.projects.associateBy { it.id }
        selected.projects.forEach { record ->
            localProjects[record.id]?.let {
                add(RecoveryConflict(RecoveryRecordKey(RecoveryRecordKind.PROJECT, record.id), record.title, it.title))
            }
        }
        val localTasks = local.tasks.associateBy { it.id }
        selected.tasks
            .filter { it.id in localTasks }
            .sortedBy { it.isSkipped || it.isInTrash }
            .distinctBy { it.seriesKey }
            .forEach { record ->
                val existing = localTasks.getValue(record.id)
                add(
                    RecoveryConflict(
                        key = RecoveryRecordKey(RecoveryRecordKind.ITEM, record.id),
                        backupTitle = record.title,
                        existingTitle = existing.title,
                        existingInTrash = existing.isInTrash,
                        isPrivate = record.isPrivate || existing.isPrivate,
                    ),
                )
            }
        val localPeople = local.people.associateBy { it.id }
        selected.people.forEach { record ->
            localPeople[record.id]?.let {
                val key = RecoveryRecordKey(RecoveryRecordKind.PERSON, record.id)
                add(RecoveryConflict(key, record.displayName, it.displayName))
            }
        }
        val localAssets = local.assets.associateBy { it.id }
        selected.assets.forEach { record ->
            localAssets[record.id]?.let {
                val key = RecoveryRecordKey(RecoveryRecordKind.ASSET, record.id)
                add(RecoveryConflict(key, record.displayName, it.displayName))
            }
        }
    }

    private fun <T> assignIds(
        rows: List<T>,
        backupRows: List<T>,
        localRows: List<T>,
        policy: RecoveryConflictPolicy,
        id: (T) -> Long,
    ): Map<Long, Long> {
        val used = localRows.map(id).toSet()
        val fresh = FreshIds(used + backupRows.map(id))
        return buildMap {
            rows.map(id).forEach { recordId ->
                when {
                    recordId !in used -> put(recordId, recordId)
                    policy == RecoveryConflictPolicy.CREATE_COPY -> put(recordId, fresh.next())
                }
            }
        }
    }

    private fun assignTaskIds(
        rows: List<Task>,
        backup: RecoveryData,
        local: RecoveryData,
        sameTasks: Set<Long>,
        policy: RecoveryConflictPolicy,
    ): Map<Long, Long> {
        val used = local.tasks.map { it.id }.toSet()
        if (policy == RecoveryConflictPolicy.CREATE_COPY) {
            // Serinin bir satırı bile çakışırsa tamamı kopyalanır; kopya eski seriyle karışmaz.
            val localSeries = local.tasks.mapNotNull { it.seriesId }.toSet()
            val fresh = FreshIds(used + backup.tasks.map { it.id })
            return rows.groupBy { it.seriesKey }.values.flatMap { members ->
                val copy = members.any { it.id in used || it.seriesId in localSeries }
                members.map { it.id to if (copy) fresh.next() else it.id }
            }.toMap()
        }
        val anchors = backup.tasks.map { it.id }.toSet()
        val occurrences = local.tasks.mapNotNull { row -> row.date?.let { row.seriesId to it } }.toSet()
        return rows.filter { task ->
            val joinsLocalSeries = task.seriesId in anchors &&
                (task.seriesId !in used || task.seriesId in sameTasks)
            task.id !in used &&
                !(joinsLocalSeries && task.date != null && (task.seriesId to task.date) in occurrences)
        }.associate { it.id to it.id }
    }

    private fun <T> sameRecords(
        backup: List<T>,
        local: List<T>,
        id: (T) -> Long,
        createdAt: (T) -> Long,
    ): Set<Long> {
        val existing = local.associate { id(it) to createdAt(it) }
        return backup.filter { existing[id(it)] == createdAt(it) }.map(id).toSet()
    }

    private fun Attachment.ownedBy(
        tasks: References,
        people: References,
        assets: References,
        projects: References,
    ): Attachment? {
        val planned = copy(
            id = 0,
            taskId = tasks.added[taskId],
            personId = people.added[personId],
            assetId = assets.added[assetId],
            projectId = projects.added[projectId],
        )
        return planned.takeIf {
            it.taskId != null || it.personId != null || it.assetId != null || it.projectId != null
        }
    }

    /** Basılı kutu etiketi çalışmaya devam eder; başka kutuya geçmiş etiket alınmaz. */
    private fun Asset.recoveredBoxLabel(local: List<Asset>): String? {
        if (boxName == null) return null
        local.firstOrNull { it.roomName == roomName && it.boxName == boxName && it.boxLabelId != null }
            ?.let { return it.boxLabelId }
        return boxLabelId?.takeIf { label -> local.none { it.boxLabelId == label } }
    }

    private fun DecisionNote.relinked(tasks: References): DecisionNote = copy(
        reviewTaskId = tasks.resolve(reviewTaskId),
        decisions = decisions.map { it.copy(taskId = tasks.resolve(it.taskId)) },
    )

    private fun Task.withSeries(previousId: Long?, seriesId: Long?): Task =
        if (previousId != null && seriesId == null) {
            // Serinin kaynağı yok; satır tek seferlik kayıt olarak kurtarılır.
            copy(
                seriesId = null,
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.NONE,
                repeatOptions = RepeatOptions(),
            )
        } else {
            copy(seriesId = seriesId)
        }

    private fun Map<Long, Task>.dependsOn(start: Long, target: Long): Boolean {
        val pending = ArrayDeque(listOf(start))
        val visited = mutableSetOf<Long>()
        while (pending.isNotEmpty()) {
            val id = pending.removeFirst()
            if (!visited.add(id)) continue
            val prerequisites = this[id]?.prerequisiteIds.orEmpty()
            if (target in prerequisites) return true
            pending += prerequisites
        }
        return false
    }

    private val Task.seriesKey: Pair<Boolean, Long>
        get() = (seriesId != null) to (seriesId ?: id)

    private class FreshIds(used: Set<Long>) {
        private var last = used.maxOrNull() ?: 0L
        fun next(): Long = ++last
    }

    private class References(val added: Map<Long, Long>, private val existing: Set<Long>) {
        fun resolve(id: Long?): Long? = id?.let { added[it] ?: it.takeIf(existing::contains) }
    }

    private class CategoryResolver(backup: List<Category>, private val local: List<Category>) {
        private val source = backup.associateBy { it.id }
        private val fresh = FreshIds((local + backup).map { it.id }.toSet())
        private val resolved = mutableMapOf<Long, Long>()
        val added = mutableListOf<Category>()

        fun optional(id: Long): Long? {
            val category = source[id] ?: return null
            return resolved.getOrPut(id) {
                val matches = local.filter { it.name.trim().equals(category.name.trim(), ignoreCase = true) }
                (matches.firstOrNull { it.id == id } ?: matches.firstOrNull())?.id
                    ?: category.copy(id = if (local.any { it.id == id }) fresh.next() else id)
                        .also { added += it }.id
            }
        }

        fun required(id: Long): Long = optional(id)
            ?: local.firstOrNull()?.id
            ?: source.keys.firstOrNull()?.let(::optional)
            ?: error("Kategori yok")
    }

    private class NotebookResolver(backup: List<Notebook>, private val local: List<Notebook>) {
        private val source = backup.associateBy { it.id }
        private val fresh = FreshIds((local + backup).map { it.id }.toSet())
        private val resolved = mutableMapOf<Long, Long>()
        val added = mutableListOf<Notebook>()

        fun optional(id: Long): Long? {
            val notebook = source[id] ?: return null
            return resolved.getOrPut(id) {
                val matches = local.filter { it.title.trim().equals(notebook.title.trim(), ignoreCase = true) }
                (matches.firstOrNull { it.id == id } ?: matches.firstOrNull())?.id
                    ?: notebook.copy(id = if (local.any { it.id == id }) fresh.next() else id)
                        .also { added += it }.id
            }
        }
    }
}
