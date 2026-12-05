package com.example

import com.example.domain.SimpleDate
import com.example.ui.CalendarNavigationTarget
import com.example.ui.SeleniaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import androidx.lifecycle.viewModelScope
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarNavigationRegressionTest {
    @Test fun monthBrowsingClampsAndDoesNotSelectADifferentDay() {
        val selected = SimpleDate(2026, 12, 31)
        val target = CalendarNavigationTarget(selected, 2200, 12)
        assertEquals(target, target.moveMonth(1))
        assertEquals(CalendarNavigationTarget(selected, 1800, 1), target.moveMonth(Int.MIN_VALUE))
        assertEquals(SimpleDate(2028, 2, 29), target.jump(2028, 2).date)
        assertEquals(SimpleDate(2200, 12, 31), target.select(SimpleDate(2201, 1, 1)).date)
        assertEquals(SimpleDate(1800, 1, 1), target.select(SimpleDate(1799, 12, 31)).date)
    }

    @Test fun latestNavigationWinsAndUnrelatedStateSurvives() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val vm = SeleniaViewModel(calendarDispatcher = dispatcher)
        try {
            vm.selectDate(SimpleDate(2026, 12, 1))
            vm.stepSelectedDay(1)
            vm.stepSelectedDay(1)
            vm.toggleRadiansMode()
            advanceUntilIdle()
            val state = vm.uiState.value
            assertEquals(SimpleDate(2026, 12, 3), state.selectedDate)
            assertEquals(state.selectedDate, state.selectedDayLunarInfo.date)
            assertEquals(2026, state.displayYear)
            assertEquals(12, state.displayMonth)
            assertTrue(state.isRadiansMode)
            assertTrue(state.calendarCells.any { it.date == state.selectedDate && it.isCurrentMonth })
            vm.changeMonth(1)
            vm.changeMonth(1)
            advanceUntilIdle()
            val browsed = vm.uiState.value
            assertEquals(SimpleDate(2026, 12, 3), browsed.selectedDate)
            assertEquals(2027, browsed.displayYear)
            assertEquals(2, browsed.displayMonth)
            assertTrue(browsed.calendarCells.any { it.isCurrentMonth && it.date.month == 2 })
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }
    @Test fun midnightRefreshAndRapidNavigationPublishOneCoherentSnapshot() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val vm = SeleniaViewModel(calendarDispatcher = dispatcher)
        try {
            val today = vm.uiState.value.today
            val tomorrow = com.example.domain.LunarAstronomer.addDays(today, 1)
            assertTrue(vm.refreshCalendarDate(tomorrow))
            vm.stepSelectedDay(1)
            advanceUntilIdle()
            val next = vm.uiState.value
            assertEquals(tomorrow, next.today)
            assertEquals(com.example.domain.LunarAstronomer.addDays(tomorrow, 1), next.selectedDate)
            assertEquals(next.selectedDate, next.selectedDayLunarInfo.date)
            assertTrue(next.calendarCells.filter { it.isToday }.all { it.date == tomorrow })
            assertFalse(vm.refreshCalendarDate(tomorrow))
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }
}
