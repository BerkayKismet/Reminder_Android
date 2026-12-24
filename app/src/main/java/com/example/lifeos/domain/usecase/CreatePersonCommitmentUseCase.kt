package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.PersonCommitmentKind
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.PersonRepository
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

class CreatePersonCommitmentUseCase @Inject constructor(
    private val people: PersonRepository,
    private val categories: CategoryRepository,
    private val addTask: AddTaskUseCase,
) {
    suspend operator fun invoke(
        personId: Long,
        kind: PersonCommitmentKind,
        title: String,
        date: LocalDate,
    ): Task? = people.withPersonTransaction {
        val person = people.getPersonById(personId)?.takeUnless { it.isArchived }
            ?: return@withPersonTransaction null
        val name = title.trim().takeIf { it.isNotEmpty() } ?: return@withPersonTransaction null
        val available = categories.getAllCategoriesSync()
        val category = available.firstOrNull { it.name == "İlişkiler" } ?: available.firstOrNull()
            ?: return@withPersonTransaction null
        addTask(
            AddTaskParams(
                title = name,
                description = "",
                date = date,
                isRepeating = false,
                repeatInterval = 0,
                repeatType = RepeatType.NONE,
                notificationTime = LocalTime.of(9, 0),
                hasNotification = true,
                remindBeforeOffsets = listOf(0),
                categoryId = category.id,
                isPrivate = true,
                kind = if (kind == PersonCommitmentKind.PROMISE) LifeItemKind.TASK else LifeItemKind.REMINDER,
                personId = person.id,
                personCommitment = kind,
            ),
        ).primary
    }
}
