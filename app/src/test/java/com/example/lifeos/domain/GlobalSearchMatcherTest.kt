package com.example.lifeos.domain

import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GlobalSearchMatcherTest {

    @Test
    fun searchAllMatchesTitlePersonAndProject() {
        val people = listOf(Person(id = 1, displayName = "Ayşe"))
        val projects = listOf(
            Project(id = 9, title = "Taşınma", categoryId = 2),
        )
        val categories = listOf(Category(id = 2, name = "Ev", color = 1L))
        val tasks = listOf(
            Task(
                id = 3,
                title = "Kutu topla",
                date = LocalDate.of(2026, 4, 1),
                categoryId = 2,
                personId = 1,
                projectId = 9,
                gtdStatus = GtdStatus.NEXT,
            ),
        )

        val byTitle = GlobalSearchMatcher.searchAll(
            query = "kutu",
            tasks = tasks,
            people = people,
            assets = emptyList(),
            projects = projects,
            categories = categories,
        )
        assertTrue(byTitle.any { it.type == GlobalSearchHitType.TASK && it.id == 3L })

        val byPerson = GlobalSearchMatcher.searchAll(
            query = "Ayşe",
            tasks = tasks,
            people = people,
            assets = emptyList(),
            projects = projects,
            categories = categories,
        )
        assertTrue(byPerson.any { it.type == GlobalSearchHitType.PERSON })
        assertTrue(byPerson.any { it.type == GlobalSearchHitType.TASK })

        val byProject = GlobalSearchMatcher.searchAll(
            query = "taşınma",
            tasks = tasks,
            people = people,
            assets = emptyList(),
            projects = projects,
            categories = categories,
        )
        assertEquals(1, byProject.count { it.type == GlobalSearchHitType.PROJECT })
    }

    @Test
    fun isGtdScheduledOnlyForNextAndWaiting() {
        val base = Task(
            title = "x",
            date = LocalDate.of(2026, 4, 1),
            categoryId = 1,
        )
        assertTrue(base.copy(gtdStatus = GtdStatus.NEXT).isGtdScheduled())
        assertTrue(base.copy(gtdStatus = GtdStatus.WAITING).isGtdScheduled())
        assertTrue(!base.copy(gtdStatus = GtdStatus.INBOX).isGtdScheduled())
        assertTrue(!base.copy(gtdStatus = GtdStatus.SOMEDAY).isGtdScheduled())
    }
}
