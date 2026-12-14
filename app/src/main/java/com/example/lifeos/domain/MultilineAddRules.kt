package com.example.lifeos.domain

import com.example.lifeos.domain.model.SubTask
import java.util.UUID

/** Yapıştırılan çok satırlı metnin nasıl kaydedileceği (T2). */
enum class MultilineAddMode {
    /** Her dolu satır ayrı görev. */
    SEPARATE_TASKS,

    /** İlk satır başlık, kalanlar kontrol listesi maddeleri. */
    CHECKLIST,
}

/**
 * Önizlemede düzenlenebilir satır.
 * Boş satırlar onayda atlanır; metin silinince satır kaybolmaz (düzeltilebilir).
 */
data class MultilineAddLine(
    val id: String,
    val text: String,
) {
    val trimmed: String get() = text.trim()
    val isUsable: Boolean get() = trimmed.isNotEmpty()
}

data class MultilineAddPreview(
    val sourceText: String,
    val mode: MultilineAddMode,
    val lines: List<MultilineAddLine>,
) {
    val usableTitles: List<String>
        get() = lines.map { it.trimmed }.filter { it.isNotEmpty() }

    val canConfirm: Boolean
        get() = when (mode) {
            MultilineAddMode.SEPARATE_TASKS -> usableTitles.isNotEmpty()
            MultilineAddMode.CHECKLIST -> usableTitles.isNotEmpty()
        }

    val blankLineCount: Int
        get() = lines.count { !it.isUsable }
}

data class MultilineChecklistPlan(
    val title: String,
    val subtasks: List<SubTask>,
)

/**
 * T2 çok satırlı ekleme: yapıştırılan satırları ayrı işler veya tek kontrol listesi olarak planlar.
 * Boş satırlar atlanır; hatalı (boş) satır önizlemede kalır ve metin kaybolmadan düzeltilir.
 */
object MultilineAddRules {
    fun hasMultipleEntries(raw: String): Boolean =
        splitNonBlankLines(raw).size >= 2

    fun splitNonBlankLines(raw: String): List<String> =
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

    /**
     * Önizlemeyi kaynak metinden üretir.
     * Kaynakta boş olan satırlar atlanır; düzenleme sırasında boşalan satırlar korunur.
     */
    fun startPreview(
        raw: String,
        mode: MultilineAddMode = MultilineAddMode.SEPARATE_TASKS,
    ): MultilineAddPreview? {
        val entries = splitNonBlankLines(raw)
        if (entries.size < 2) return null
        return MultilineAddPreview(
            sourceText = raw,
            mode = mode,
            lines = entries.map { title ->
                MultilineAddLine(id = newLineId(), text = title)
            },
        )
    }

    fun setMode(preview: MultilineAddPreview, mode: MultilineAddMode): MultilineAddPreview =
        preview.copy(mode = mode)

    fun updateLine(
        preview: MultilineAddPreview,
        lineId: String,
        text: String,
    ): MultilineAddPreview =
        preview.copy(
            lines = preview.lines.map { line ->
                if (line.id == lineId) line.copy(text = text) else line
            },
        )

    fun removeLine(preview: MultilineAddPreview, lineId: String): MultilineAddPreview =
        preview.copy(lines = preview.lines.filterNot { it.id == lineId })

    /** Kaynak metne dön (vazgeç); önizleme kapanır. */
    fun restoreSourceText(preview: MultilineAddPreview): String = preview.sourceText

    fun planSeparateTasks(preview: MultilineAddPreview): List<String> =
        planSeparateTasks(preview.usableTitles)

    fun planSeparateTasks(titles: List<String>): List<String> =
        titles.map { it.trim() }.filter { it.isNotEmpty() }

    fun planChecklist(preview: MultilineAddPreview): MultilineChecklistPlan? =
        planChecklist(preview.usableTitles)

    fun planChecklist(titles: List<String>): MultilineChecklistPlan? {
        val usable = titles.map { it.trim() }.filter { it.isNotEmpty() }
        if (usable.isEmpty()) return null
        val title = usable.first()
        val subtasks = usable.drop(1).map { item ->
            SubTask(id = newLineId(), title = item)
        }
        return MultilineChecklistPlan(title = title, subtasks = subtasks)
    }

    private fun newLineId(): String = UUID.randomUUID().toString()
}
