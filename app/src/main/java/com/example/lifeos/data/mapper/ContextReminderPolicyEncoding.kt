package com.example.lifeos.data.mapper

import com.example.lifeos.domain.model.ContextReminderPolicy
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

internal object ContextReminderPolicyEncoding {
    fun encode(policy: ContextReminderPolicy): String? {
        if (policy == ContextReminderPolicy()) return null
        val fields = listOf(
            policy.days.sorted().joinToString(",") { it.value.toString() },
            policy.start.toString(),
            policy.end.toString(),
            policy.cooldownMinutes?.toString().orEmpty(),
        )
        val fallback = policy.locationFallbackAt ?: return fields.joinToString("|")
        return (fields + fallback.toString()).joinToString("|")
    }

    fun decode(value: String?): ContextReminderPolicy {
        val fields = value?.split('|') ?: return ContextReminderPolicy()
        if (fields.size !in 4..5) return ContextReminderPolicy()
        return runCatching {
            ContextReminderPolicy(
                days = fields[0].split(',').map { DayOfWeek.of(it.toInt()) }.toSet(),
                start = LocalTime.parse(fields[1]),
                end = LocalTime.parse(fields[2]),
                cooldownMinutes = fields[3].takeIf { it.isNotEmpty() }?.toInt()?.also {
                    require(it in 0..1440)
                },
                locationFallbackAt = fields.getOrNull(4)?.let {
                    runCatching { LocalDateTime.parse(it) }.getOrNull()
                },
            )
        }.getOrDefault(ContextReminderPolicy())
    }
}
