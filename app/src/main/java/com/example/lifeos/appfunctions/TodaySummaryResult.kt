package com.example.lifeos.appfunctions

import androidx.appfunctions.AppFunctionSerializable

/** summarizeToday sonucu: bugünün sayısal özeti. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class TodaySummaryResult(
    /** Bugün tamamlanmamış açık görev sayısı. */
    val openTaskCount: Int,
    /** Aktif alışkanlık sayısı. */
    val habitCount: Int,
    /** Gecikmiş (overdue) görev sayısı. */
    val overdueTaskCount: Int,
)
