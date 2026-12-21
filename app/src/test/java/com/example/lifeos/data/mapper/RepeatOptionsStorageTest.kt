package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.MonthlyRepeatPattern
import com.example.lifeos.domain.model.RepeatOptions
import com.example.lifeos.domain.model.RepeatType
import com.example.lifeos.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RepeatOptionsStorageTest {
    @Test
    fun roomMappingPreservesTheRuleAndBothLimits() {
        val task = Task(
            title = "Month end",
            categoryId = 1L,
            repeatType = RepeatType.MONTHLY,
            repeatOptions = RepeatOptions(
                monthlyPattern = MonthlyRepeatPattern.LAST_WORKDAY,
                endDate = LocalDate.parse("2027-12-31"),
                totalOccurrences = 8,
            ),
        )

        assertEquals(task.repeatOptions, task.toEntity().toDomain().repeatOptions)
    }

    @Test
    fun templateScheduleRoundTripsAndLegacyRulesStillDecode() {
        val legacy = "0|DAY_OF_MONTH||4"
        val rule = RepeatOptionsStorage.decode(legacy)
        assertEquals(RepeatOptions(totalOccurrences = 4), rule)
        val split = rule.copy(
            scheduleOrigin = LocalDate.parse("2027-01-31"),
            scheduleFrom = LocalDate.parse("2027-02-28"),
            scheduleUntil = LocalDate.parse("2027-04-30"),
        )
        assertEquals(split, RepeatOptionsStorage.decode(RepeatOptionsStorage.encode(split)))
        assertEquals(legacy, RepeatOptionsStorage.encode(split.withoutTemplateSchedule()))
    }

    @Test
    fun completionSuccessorRoundTripsThroughTaskStorage() {
        val task = Task(
            title = "Maintenance",
            categoryId = 1,
            repeatType = RepeatType.AFTER_COMPLETION,
            repeatOptions = RepeatOptions(totalOccurrences = 3, completionSuccessorId = 42),
        )

        val restored = task.toEntity().toDomain()
        assertEquals(task.repeatType, restored.repeatType)
        assertEquals(task.repeatOptions, restored.repeatOptions)
    }

    @Test
    fun missingOrEmptyStorageKeepsLegacyUnboundedRule() {
        assertEquals(RepeatOptions(), RepeatOptionsStorage.decode(null))
        assertEquals(RepeatOptions(), RepeatOptionsStorage.decode(""))
        assertNull(RepeatOptionsStorage.encode(RepeatOptions()))
    }
}
