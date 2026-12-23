package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.EveningWindDownRules
import com.example.lifeos.domain.UndatedInboxRules
import com.example.lifeos.domain.movedToPlanSlot
import com.example.lifeos.domain.scheduleZone
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.Task
import com.example.lifeos.domain.repository.TaskRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

data class PlanBlockMove(val before: Task, val after: Task)

/**
 * Görev tarihini bugün / yarın / +N gün / hafta sonuna kaydırır.
 * [Task.rescheduleCount] artar; tamamlanmış veya arşivlenmiş görevde no-op.
 */
class RescheduleTaskDateUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke(taskId: Long, targetDate: LocalDate): Task? {
        val task = taskRepository.getTaskById(taskId) ?: return null
        if (!canReschedule(task)) return null
        if (task.date == targetDate) return task
        val updated = UndatedInboxRules.planOntoDate(task, targetDate)
        taskRepository.updateTask(updated)
        return updated
    }

    suspend fun movePreparationToEvening(
        expected: Task,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): PlanBlockMove? = taskRepository.withTaskTransaction {
        val current = taskRepository.getTaskById(expected.id) ?: return@withTaskTransaction null
        if (current != expected || now.toLocalTime().isBefore(EveningWindDownRules.START_TIME) ||
            !EveningWindDownRules.canMoveToEvening(current, now.toLocalDate())
        ) return@withTaskTransaction null

        val slot = now.withZoneSameInstant(current.scheduleZone(now.zone)).withSecond(0).withNano(0)
        val updated = UndatedInboxRules.planOntoDate(current, slot.toLocalDate())
            .copy(planTime = slot.toLocalTime())
        taskRepository.updateTask(updated)
        PlanBlockMove(before = current, after = updated)
    }

    suspend fun movePlanBlock(
        taskId: Long,
        date: LocalDate,
        time: LocalTime,
        expectedTask: Task? = null,
    ): PlanBlockMove? = taskRepository.withTaskTransaction {
        val task = taskRepository.getTaskById(taskId) ?: return@withTaskTransaction null
        if (expectedTask != null && task != expectedTask) return@withTaskTransaction null
        if (!canMovePlanBlock(task)) return@withTaskTransaction null
        if (task.date == date && task.planTime == time) return@withTaskTransaction null

        val moved = task.movedToPlanSlot(date, time)
        taskRepository.updateTask(moved)
        PlanBlockMove(before = task, after = moved)
    }

    suspend fun undoPlanBlockMove(move: PlanBlockMove): Task? = taskRepository.withTaskTransaction {
        val current = taskRepository.getTaskById(move.after.id) ?: return@withTaskTransaction null
        if (!canMovePlanBlock(current) ||
            current.date != move.after.date ||
            current.planTime != move.after.planTime ||
            current.notificationTime != move.after.notificationTime ||
            current.rescheduleCount != move.after.rescheduleCount
        ) return@withTaskTransaction null

        val restored = current.copy(
            date = move.before.date,
            planTime = move.before.planTime,
            notificationTime = move.before.notificationTime,
            rescheduleCount = move.before.rescheduleCount,
        )
        taskRepository.updateTask(restored)
        restored
    }

    suspend fun toToday(taskId: Long, today: LocalDate = LocalDate.now()): Task? =
        invoke(taskId, today)

    suspend fun toTomorrow(taskId: Long, today: LocalDate = LocalDate.now()): Task? =
        invoke(taskId, today.plusDays(1))

    /**
     * Bugün [EVENING_HOUR]:00’a (geçildiyse yarına) kaydırır; bildirim açılır.
     */
    suspend fun toThisEvening(
        taskId: Long,
        now: LocalDateTime = LocalDateTime.now(),
    ): Task? {
        val task = taskRepository.getTaskById(taskId) ?: return null
        if (!canReschedule(task)) return null
        val (date, time) = thisEveningTarget(now)
        if ((task.date == date) &&
            (task.notificationTime == time) &&
            task.hasNotification
        ) {
            return task
        }
        val updated = task.copy(
            date = date,
            notificationTime = time,
            hasNotification = true,
            rescheduleCount = task.rescheduleCount + 1,
        )
        taskRepository.updateTask(updated)
        return updated
    }

    suspend fun shiftByDays(taskId: Long, days: Long): Task? {
        val task = taskRepository.getTaskById(taskId) ?: return null
        if (!canReschedule(task)) return null
        val date = task.date ?: return null
        return invoke(taskId, date.plusDays(days))
    }

    suspend fun rescheduleMany(
        taskIds: Collection<Long>,
        targetDate: LocalDate,
    ): List<Task> {
        if (taskIds.isEmpty()) return emptyList()
        val updated = mutableListOf<Task>()
        taskIds.forEach { id ->
            val existing = taskRepository.getTaskById(id) ?: return@forEach
            if (!canReschedule(existing) || (existing.date == targetDate)) return@forEach
            invoke(id, targetDate)?.let(updated::add)
        }
        return updated
    }

    companion object {
        fun canReschedule(task: Task): Boolean =
            !task.isCompleted && !task.isArchived && when (task.kind) {
                LifeItemKind.TASK,
                LifeItemKind.EVENT,
                LifeItemKind.REMINDER,
                -> true
                LifeItemKind.HABIT,
                LifeItemKind.NOTE,
                -> false
            }

        fun canMovePlanBlock(task: Task): Boolean =
            canReschedule(task) && !task.isSkipped && !task.isInTrash &&
                task.date != null && task.planTime != null && task.allDayEventDays == null

        /** Bugün cumartesi/pazar ise bugün; değilse bir sonraki cumartesi. */
        fun nextWeekend(today: LocalDate = LocalDate.now()): LocalDate {
            return when (today.dayOfWeek) {
                DayOfWeek.SATURDAY,
                DayOfWeek.SUNDAY,
                -> today
                else -> today.with(TemporalAdjusters.next(DayOfWeek.SATURDAY))
            }
        }

        const val EVENING_HOUR: Int = 19

        data class DateTimeTarget(
            val date: LocalDate,
            val time: LocalTime,
        )

        fun thisEveningTarget(now: LocalDateTime = LocalDateTime.now()): DateTimeTarget {
            val evening = LocalTime.of(EVENING_HOUR, 0)
            return if (!now.toLocalTime().isAfter(evening)) {
                DateTimeTarget(date = now.toLocalDate(), time = evening)
            } else {
                DateTimeTarget(date = now.toLocalDate().plusDays(1), time = evening)
            }
        }
    }
}
