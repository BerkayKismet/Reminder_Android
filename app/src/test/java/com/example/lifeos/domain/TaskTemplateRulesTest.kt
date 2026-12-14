package com.example.lifeos.domain

import com.example.lifeos.domain.model.TaskTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskTemplateRulesTest {

    @Test
    fun editNormalizesFieldsAndClearsBuiltIn() {
        val edited = TaskTemplateRules.edit(
            template = sample(builtIn = true),
            name = "  Toplantı  ",
            title = "  Haftalık sync  ",
            description = "  notlar  ",
        )
        assertNotNull(edited)
        assertEquals("Toplantı", edited!!.name)
        assertEquals("Haftalık sync", edited.title)
        assertEquals("notlar", edited.description)
        assertFalse(edited.builtIn)
    }

    @Test
    fun editRejectsBlankNameOrTitle() {
        assertNull(TaskTemplateRules.edit(sample(), name = "  ", title = "Başlık"))
        assertNull(TaskTemplateRules.edit(sample(), name = "Ad", title = ""))
    }

    @Test
    fun duplicateCreatesNewIdAndCopyNameWithoutTouchingSource() {
        val source = sample(id = "src", name = "Alışveriş", builtIn = true)
        val copy = TaskTemplateRules.duplicate(
            source = source,
            existingNames = listOf(source.name),
            newId = "copy-1",
        )
        assertEquals("copy-1", copy.id)
        assertEquals("Alışveriş (kopya)", copy.name)
        assertEquals(source.title, copy.title)
        assertEquals(source.subtaskTitles, copy.subtaskTitles)
        assertFalse(copy.builtIn)
        assertNotEquals(source.id, copy.id)
    }

    @Test
    fun duplicateIncrementsCopySuffixWhenTaken() {
        val name = TaskTemplateRules.uniqueCopyName(
            baseName = "Alışveriş (kopya)",
            existingNames = listOf("Alışveriş", "Alışveriş (kopya)"),
        )
        assertEquals("Alışveriş (kopya 2)", name)
    }

    @Test
    fun moveUpAndDownReorderList() {
        val a = sample(id = "a", name = "A")
        val b = sample(id = "b", name = "B")
        val c = sample(id = "c", name = "C")
        val list = listOf(a, b, c)

        assertEquals(listOf(b, a, c), TaskTemplateRules.moveUp(list, "b"))
        assertEquals(listOf(a, c, b), TaskTemplateRules.moveDown(list, "b"))
        assertNull(TaskTemplateRules.moveUp(list, "a"))
        assertNull(TaskTemplateRules.moveDown(list, "c"))
    }

    @Test
    fun removeDropsOnlyTemplateId() {
        val a = sample(id = "a")
        val b = sample(id = "b")
        assertEquals(listOf(b), TaskTemplateRules.remove(listOf(a, b), "a"))
        assertTrue(TaskTemplateRules.remove(listOf(a, b), "missing").containsAll(listOf(a, b)))
    }

    @Test
    fun upsertKeepsPositionWhenEditing() {
        val a = sample(id = "a", name = "A")
        val b = sample(id = "b", name = "B")
        val edited = b.copy(name = "B2")
        assertEquals(
            listOf(a, edited),
            TaskTemplateRules.upsert(listOf(a, b), edited),
        )
    }

    @Test
    fun reorderByIdsRequiresExactIdSet() {
        val a = sample(id = "a")
        val b = sample(id = "b")
        assertEquals(
            listOf(b, a),
            TaskTemplateRules.reorderByIds(listOf(a, b), listOf("b", "a")),
        )
        assertNull(TaskTemplateRules.reorderByIds(listOf(a, b), listOf("a")))
        assertNull(TaskTemplateRules.reorderByIds(listOf(a, b), listOf("a", "x")))
    }

    private fun sample(
        id: String = "id",
        name: String = "Şablon",
        builtIn: Boolean = false,
    ): TaskTemplate = TaskTemplate(
        id = id,
        name = name,
        title = "Başlık",
        description = "Açıklama",
        subtaskTitles = listOf("Adım 1"),
        builtIn = builtIn,
    )
}
