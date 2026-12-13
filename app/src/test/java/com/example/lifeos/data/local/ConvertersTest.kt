package com.example.lifeos.data.local

import com.example.lifeos.domain.model.AssetType
import com.example.lifeos.domain.model.ContextTriggerType
import com.example.lifeos.domain.model.GoalPeriod
import com.example.lifeos.domain.model.GoalStatus
import com.example.lifeos.domain.model.GtdStatus
import com.example.lifeos.domain.model.LifeItemKind
import com.example.lifeos.domain.model.PlaceKind
import com.example.lifeos.domain.model.ProjectStatus
import com.example.lifeos.domain.model.SharedListMembership
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun localDateRoundTrip() {
        val date = LocalDate.of(2026, 12, 13)
        assertEquals("2026-12-13", converters.fromLocalDate(date))
        assertEquals(date, converters.toLocalDate("2026-12-13"))
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))
    }

    @Test
    fun localTimeRoundTrip() {
        val time = LocalTime.of(8, 45)
        assertEquals("08:45", converters.fromLocalTime(time))
        assertEquals(time, converters.toLocalTime("08:45"))
        assertNull(converters.toLocalTime(null))
    }

    @Test
    fun enumConverters_roundTripKnownValues() {
        assertEquals("TASK", converters.fromLifeItemKind(LifeItemKind.TASK))
        assertEquals(LifeItemKind.HABIT, converters.toLifeItemKind("habit"))

        assertEquals("ARRIVE", converters.fromContextTriggerType(ContextTriggerType.ARRIVE))
        assertEquals(ContextTriggerType.WIFI, converters.toContextTriggerType("wifi"))

        assertEquals("NEXT", converters.fromGtdStatus(GtdStatus.NEXT))
        assertEquals(GtdStatus.SOMEDAY, converters.toGtdStatus("someday"))

        assertEquals("ACTIVE", converters.fromProjectStatus(ProjectStatus.ACTIVE))
        assertEquals(ProjectStatus.DONE, converters.toProjectStatus("done"))

        assertEquals("ACTIVE", converters.fromGoalStatus(GoalStatus.ACTIVE))
        assertEquals(GoalStatus.PAUSED, converters.toGoalStatus("paused"))

        assertEquals("WEEKLY", converters.fromGoalPeriod(GoalPeriod.WEEKLY))
        assertEquals(GoalPeriod.YEARLY, converters.toGoalPeriod("yearly"))

        assertEquals("HOME", converters.fromPlaceKind(PlaceKind.HOME))
        assertEquals(PlaceKind.WORK, converters.toPlaceKind("work"))

        assertEquals("VEHICLE", converters.fromAssetType(AssetType.VEHICLE))
        assertEquals(AssetType.OTHER, converters.toAssetType("unknown-type"))

        assertEquals("OWNER", converters.fromSharedListMembership(SharedListMembership.OWNER))
        assertEquals(
            SharedListMembership.MEMBER,
            converters.toSharedListMembership("member"),
        )
    }

    @Test
    fun enumConverters_unknownOrNullFallBackToDefaults() {
        assertEquals(LifeItemKind.TASK, converters.toLifeItemKind(null))
        assertEquals(LifeItemKind.TASK, converters.toLifeItemKind("nope"))
        assertEquals(ContextTriggerType.NONE, converters.toContextTriggerType(null))
        assertEquals(GtdStatus.INBOX, converters.toGtdStatus(""))
        assertEquals(PlaceKind.CUSTOM, converters.toPlaceKind("garage"))
        assertEquals(AssetType.OTHER, converters.toAssetType(null))
    }
}
