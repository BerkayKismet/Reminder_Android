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
    fun missingOrEmptyStorageKeepsLegacyUnboundedRule() {
        assertEquals(RepeatOptions(), RepeatOptionsStorage.decode(null))
        assertEquals(RepeatOptions(), RepeatOptionsStorage.decode(""))
        assertNull(RepeatOptionsStorage.encode(RepeatOptions()))
    }
}
