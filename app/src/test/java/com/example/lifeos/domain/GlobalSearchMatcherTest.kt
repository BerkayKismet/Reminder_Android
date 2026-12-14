package com.example.lifeos.domain

import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.SubTask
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
    fun searchAllMatchesPlaceListSubtaskAndAttachmentByType() {
        val places = listOf(
            Place(id = 1, key = "home", label = "Ev", kind = PlaceKind.HOME),
        )
        val sharedLists = listOf(
            SharedList(id = 4, displayName = "Haftalık market", inviteCode = "ABC123"),
        )
        val tasks = listOf(
            Task(
                id = 10,
                title = "Alışveriş",
                date = LocalDate.of(2026, 4, 2),
                categoryId = 1,
                subtasks = listOf(SubTask(id = "s1", title = "Süt al")),
                sharedListId = 4,
            ),
        )
        val attachments = listOf(
            Attachment(
                id = 7,
                displayName = "fiş-market.pdf",
                relativePath = "attachments/fis.pdf",
                mimeType = "application/pdf",
                taskId = 10,
            ),
        )

        val hits = GlobalSearchMatcher.searchAll(
            query = "market",
            tasks = tasks,
            people = emptyList(),
            assets = emptyList(),
            projects = emptyList(),
            categories = emptyList(),
            places = places,
            sharedLists = sharedLists,
            attachments = attachments,
        )
        assertTrue(hits.any { it.type == GlobalSearchHitType.SHARED_LIST && it.id == 4L })
        assertTrue(hits.any { it.type == GlobalSearchHitType.ATTACHMENT && it.id == 7L })

        val byPlace = GlobalSearchMatcher.searchAll(
            query = "Ev",
            tasks = tasks,
            people = emptyList(),
            assets = emptyList(),
            projects = emptyList(),
            categories = emptyList(),
            places = places,
            sharedLists = sharedLists,
            attachments = attachments,
        )
        assertTrue(byPlace.any { it.type == GlobalSearchHitType.PLACE && it.subtitle == "home" })

        val bySubtask = GlobalSearchMatcher.searchAll(
            query = "süt",
            tasks = tasks,
            people = emptyList(),
            assets = emptyList(),
            projects = emptyList(),
            categories = emptyList(),
            places = places,
            sharedLists = sharedLists,
            attachments = attachments,
        )
        assertTrue(
            bySubtask.any {
                it.type == GlobalSearchHitType.SUBTASK &&
                    it.id == 10L &&
                    it.title.equals("Süt al", ignoreCase = true)
            },
        )
    }

    @Test
    fun searchAllFindsFoldedTurkishQueryAndRanksExactFirst() {
        val tasks = listOf(
            Task(
                id = 1,
                title = "Çağrı",
                date = LocalDate.of(2026, 4, 1),
                categoryId = 1,
            ),
            Task(
                id = 2,
                title = "cagri notu",
                date = LocalDate.of(2026, 4, 1),
                categoryId = 1,
            ),
            Task(
                id = 3,
                title = "Başka",
                date = LocalDate.of(2026, 4, 1),
                categoryId = 1,
            ),
        )

        val hits = GlobalSearchMatcher.searchAll(
            query = "cagri",
            tasks = tasks,
            people = emptyList(),
            assets = emptyList(),
            projects = emptyList(),
            categories = emptyList(),
        )

        assertEquals(2, hits.size)
        assertTrue(hits.any { it.id == 1L && it.title == "Çağrı" })
        // "cagri notu" aksansız contains; "Çağrı" yalnız katlanmış eşleşme → tam önce.
        assertEquals(2L, hits.first().id)
        assertEquals(1L, hits[1].id)
    }

    @Test
    fun searchAllReturnsMoreThanInitialVisiblePage() {
        val tasks = (1..15).map { index ->
            Task(
                id = index.toLong(),
                title = "Not $index",
                date = LocalDate.of(2026, 4, 1),
                categoryId = 1,
            )
        }

        val hits = GlobalSearchMatcher.searchAll(
            query = "Not",
            tasks = tasks,
            people = emptyList(),
            assets = emptyList(),
            projects = emptyList(),
            categories = emptyList(),
        )

        assertEquals(15, hits.size)
        assertTrue(hits.size > GlobalSearchMatcher.INITIAL_VISIBLE_HITS)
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
        assertTrue(!base.copy(date = null, gtdStatus = GtdStatus.NEXT).isGtdScheduled())
    }
}
