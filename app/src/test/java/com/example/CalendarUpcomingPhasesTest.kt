package com.example

import com.example.domain.MajorPhaseMilestone
import com.example.domain.MoonPhaseType
import com.example.domain.SimpleDate
import com.example.ui.components.visibleCalendarPhases
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarUpcomingPhasesTest {
    @Test fun filtersAndOrdersExistingMilestonesAcrossYearBoundary() {
        val from = SimpleDate(2026,12,3)
        val first = MajorPhaseMilestone(SimpleDate(2026,12,9),MoonPhaseType.NEW_MOON,0)
        val second = MajorPhaseMilestone(SimpleDate(2026,12,17),MoonPhaseType.FIRST_QUARTER,50)
        val third = MajorPhaseMilestone(SimpleDate(2026,12,24),MoonPhaseType.FULL_MOON,100)
        val fourth = MajorPhaseMilestone(SimpleDate(2027,1,1),MoonPhaseType.LAST_QUARTER,50)
        val past = first.copy(date=SimpleDate(2026,12,2))
        val extra = first.copy(date=SimpleDate(2027,1,8))
        assertEquals(listOf(first,second,third,fourth),
            visibleCalendarPhases(from,listOf(extra,fourth,third,past,first,second,first)))
        assertEquals(emptyList<MajorPhaseMilestone>(),visibleCalendarPhases(SimpleDate(2200,12,31),
            listOf(first.copy(date=SimpleDate(2201,1,1)))))
    }
}
