package com.example.lifeos.data.backup

import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.mapper.toDomain
import com.example.lifeos.data.mapper.toEntity
import com.example.lifeos.domain.backup.RecoveryData
import com.example.lifeos.domain.backup.RecoveryPlan
import com.example.lifeos.domain.model.Attachment
import java.util.UUID

internal suspend fun TaskDatabase.readRecoveryData(): RecoveryData = RecoveryData(
    categories = categoryDao().getAllCategoriesSync().map { it.toDomain() },
    notebooks = notebookDao().getNotebooks().map { it.toDomain() },
    people = personDao().getAllPeople().map { it.toDomain() },
    assets = assetDao().getAllAssets().map { it.toDomain() },
    projects = projectDao().getAllProjects().map { it.toDomain() },
    tasks = taskDao().getAllTasks().map { it.toDomain() },
)

/** Yalnızca ekler. Room işlemi içinde çağrılır; beklenmeyen kimlik çakışması işlemi geri alır. */
internal suspend fun TaskDatabase.insertRecovered(plan: RecoveryPlan, attachments: List<Attachment>) {
    plan.categories.forEach { categoryDao().insertCategory(it.toEntity()) }
    plan.notebooks.forEach { notebookDao().insert(it.toEntity()) }
    plan.people.forEach { personDao().insertPerson(it.toEntity()) }
    plan.assets.forEach { asset ->
        val label = asset.boxLabelId ?: asset.boxName?.let { box ->
            assetDao().findBoxLabelId(asset.roomName, box) ?: UUID.randomUUID().toString()
        }
        assetDao().insertAsset(asset.copy(boxLabelId = label).toEntity())
    }
    plan.projects.forEach { projectDao().insertProject(it.toEntity()) }
    plan.tasks.forEach { task ->
        // Önkoşul listede daha sonra gelebilir; bağ tüm satırlar yazılınca kurulur.
        val id = taskDao().insertTask(task.copy(blockedByTaskId = null).toEntity())
        check(id == task.id) { "Kayıt eklenemedi" }
    }
    plan.tasks.filter { it.blockedByTaskId != null }.forEach { taskDao().updateTask(it.toEntity()) }
    if (plan.habitLogs.isNotEmpty()) {
        habitCompletionDao().insertAll(plan.habitLogs.map { it.toEntity() })
    }
    plan.noteLinks.forEach { noteLinkDao().insert(it.toEntity()) }
    if (attachments.isNotEmpty()) {
        attachmentDao().insertAttachments(attachments.map { it.toEntity() })
    }
}
