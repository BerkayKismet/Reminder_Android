package com.example.lifeos.domain.repository

import com.example.lifeos.domain.model.BusyMinutes
import com.example.lifeos.domain.model.FamilyCalendarDay
import com.example.lifeos.domain.model.FamilyCalendarResponse

interface FamilyCalendarRepository {
    suspend fun responses(listId: Long, day: FamilyCalendarDay): List<FamilyCalendarResponse>
    suspend fun receive(listId: Long, day: FamilyCalendarDay, uri: String): Boolean
    suspend fun send(
        listId: Long,
        sharingId: String,
        day: FamilyCalendarDay,
        member: String,
        busy: List<BusyMinutes>,
        uri: String,
    )
}
