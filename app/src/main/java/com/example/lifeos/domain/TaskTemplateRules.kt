package com.example.lifeos.domain

import com.example.lifeos.domain.model.TaskTemplate
import java.util.UUID

/**
 * T11 şablon kitaplığı: adlandırma, çoğaltma, sıralama ve silme.
 * Şablonlar görevlere FK taşımaz; silmek üretilmiş kayıtları etkilemez.
 */
object TaskTemplateRules {
    const val MAX_TEMPLATES = 40
    const val MAX_NAME_LENGTH = 40
    const val MAX_TITLE_LENGTH = 120
    const val MAX_DESCRIPTION_LENGTH = 500

    private val whitespace = Regex("\\s+")
    private val copySuffix = Regex(
        "\\s*\\(kopya(?:\\s+(\\d+))?\\)$",
        RegexOption.IGNORE_CASE,
    )

    fun normalizeName(raw: String): String? {
        val trimmed = raw.trim().replace(whitespace, " ")
        if (trimmed.isEmpty()) return null
        return trimmed.take(MAX_NAME_LENGTH)
    }

    fun normalizeTitle(raw: String): String? {
        val trimmed = raw.trim().replace(whitespace, " ")
        if (trimmed.isEmpty()) return null
        return trimmed.take(MAX_TITLE_LENGTH)
    }

    fun normalizeDescription(raw: String): String =
        raw.trim().replace(whitespace, " ").take(MAX_DESCRIPTION_LENGTH)

    /**
     * Ad ve başlık günceller. Geçersiz girdide null.
     * Yerleşik şablon düzenlenince [TaskTemplate.builtIn] false olur.
     */
    fun edit(
        template: TaskTemplate,
        name: String,
        title: String,
        description: String = template.description,
    ): TaskTemplate? {
        val normalizedName = normalizeName(name) ?: return null
        val normalizedTitle = normalizeTitle(title) ?: return null
        return template.copy(
            name = normalizedName,
            title = normalizedTitle,
            description = normalizeDescription(description),
            builtIn = false,
        )
    }

    /**
     * Aynı blueprint’i yeni kimlikle çoğaltır. Üretilmiş görevler etkilenmez.
     */
    fun duplicate(
        source: TaskTemplate,
        existingNames: Collection<String>,
        newId: String = UUID.randomUUID().toString(),
    ): TaskTemplate {
        val baseName = normalizeName(source.name) ?: source.name.trim()
        return source.copy(
            id = newId.ifBlank { UUID.randomUUID().toString() },
            name = uniqueCopyName(baseName, existingNames),
            builtIn = false,
        )
    }

    fun uniqueCopyName(baseName: String, existingNames: Collection<String>): String {
        val root = baseName.replace(copySuffix, "").trim().ifEmpty { baseName }
        val taken = existingNames
            .mapNotNull { normalizeName(it)?.lowercase() }
            .toHashSet()
        fun candidate(n: Int): String =
            if (n <= 1) "$root (kopya)" else "$root (kopya $n)"
        var n = 1
        while (true) {
            val name = normalizeName(candidate(n)) ?: candidate(n).take(MAX_NAME_LENGTH)
            if (name.lowercase() !in taken) return name
            n++
        }
    }

    fun upsert(existing: List<TaskTemplate>, template: TaskTemplate): List<TaskTemplate> {
        val index = existing.indexOfFirst { it.id == template.id }
        val next = if (index >= 0) {
            existing.toMutableList().also { it[index] = template }
        } else {
            existing + template
        }
        return next.take(MAX_TEMPLATES)
    }

    fun remove(existing: List<TaskTemplate>, templateId: String): List<TaskTemplate> =
        existing.filterNot { it.id == templateId }

    /**
     * [fromIndex] öğesini [toIndex] konumuna taşır.
     * Geçersiz indekste null.
     */
    fun move(templates: List<TaskTemplate>, fromIndex: Int, toIndex: Int): List<TaskTemplate>? {
        if (fromIndex !in templates.indices || toIndex !in templates.indices) return null
        if (fromIndex == toIndex) return templates
        val mutable = templates.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable.toList()
    }

    fun moveUp(templates: List<TaskTemplate>, templateId: String): List<TaskTemplate>? {
        val index = templates.indexOfFirst { it.id == templateId }
        if (index <= 0) return null
        return move(templates, index, index - 1)
    }

    fun moveDown(templates: List<TaskTemplate>, templateId: String): List<TaskTemplate>? {
        val index = templates.indexOfFirst { it.id == templateId }
        if (index < 0 || index >= templates.lastIndex) return null
        return move(templates, index, index + 1)
    }

    fun reorderByIds(
        templates: List<TaskTemplate>,
        orderedIds: List<String>,
    ): List<TaskTemplate>? {
        if (orderedIds.size != templates.size) return null
        if (orderedIds.toSet() != templates.map { it.id }.toSet()) return null
        val byId = templates.associateBy { it.id }
        return orderedIds.mapNotNull { byId[it] }
    }
}
