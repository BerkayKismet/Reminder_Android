package com.example.lifeos.ui.screens

import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeDialogsTest {
    @Test
    fun eveningOpenTasks_skipsCompletedAndPreparations_keepsOverdueFirst() {
        val overdue = listOf(
            Task(id = 1, title = "gecikmiş", categoryId = 1),
            Task(id = 2, title = "biten", categoryId = 1, isCompleted = true),
        )
        val today = listOf(
            Task(id = 3, title = "hazırlık", categoryId = 1),
            Task(id = 4, title = "bugün", categoryId = 1),
        )

        val result = eveningOpenTasks(overdue, today, preparationIds = setOf(3L))

        assertEquals(listOf(1L, 4L), result.map { it.id })
    }
}
