package com.example.lifeos.ui

import com.example.lifeos.domain.DayRecoveryPreview
import java.time.LocalDate

data class DayRecoveryState(
    val date: LocalDate,
    val selectedIds: Set<Long> = emptySet(),
    val preview: DayRecoveryPreview? = null,
    val busy: Boolean = false,
    val stale: Boolean = false,
    val failed: Boolean = false,
)
