package com.example.lifeos.domain

/**
 * Widget üst özeti — hub ile aynı truth kaynağından türetilir.
 */
data class TodayWidgetSummary(
    val openTimedCount: Int,
    val habitsRemaining: Int,
)

object TodayWidgetSummaryCalculator {
    fun from(items: Collection<TodayWidgetItem>): TodayWidgetSummary {
        val openTimed = items.count {
            !it.checked &&
                (it.itemKind == TodayWidgetItemKind.TASK || it.itemKind == TodayWidgetItemKind.EVENT)
        }
        val habitsRemaining = items.count {
            !it.checked && it.itemKind == TodayWidgetItemKind.HABIT
        }
        return TodayWidgetSummary(
            openTimedCount = openTimed,
            habitsRemaining = habitsRemaining,
        )
    }
}
