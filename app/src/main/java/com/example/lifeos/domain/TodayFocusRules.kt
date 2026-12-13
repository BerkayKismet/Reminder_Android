package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task

/**
 * Bugün hub’da “sadece N taahhüt” dilimi.
 * Açık görevleri [NowSuggestionRules] skoruyla sıralar; ilk N odak, kalanı sonra.
 */
data class TodayFocusSplit(
    val focus: List<Task>,
    val later: List<Task>,
)

object TodayFocusRules {
    const val DEFAULT_LIMIT: Int = 3

    fun split(
        openTasks: List<Task>,
        limit: Int = DEFAULT_LIMIT,
        overdue: Boolean = false,
    ): TodayFocusSplit {
        val capped = limit.coerceAtLeast(1)
        val ranked = openTasks
            .mapIndexed { index, task -> index to task }
            .sortedWith(
                compareByDescending<Pair<Int, Task>> { pair ->
                    NowSuggestionRules.score(pair.second, overdue = overdue)
                }.thenBy { pair -> pair.first },
            )
            .map { it.second }
        return TodayFocusSplit(
            focus = ranked.take(capped),
            later = ranked.drop(capped),
        )
    }
}
