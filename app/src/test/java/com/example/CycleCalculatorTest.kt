package com.example

import com.example.data.preferences.PinHasher
import com.example.domain.CalendarDayMarker
import com.example.domain.CycleCalculator
import com.example.domain.CycleDate
import com.example.domain.CyclePhase
import com.example.domain.PeriodSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleCalculatorTest {

    @Test
    fun `cycle phases progress across menstrual, follicular, ovulation, and luteal`() {
        val start = CycleDate(2026, 3, 1)
        val periods = listOf(PeriodSpan(id = 1L, startDate = start, endDate = CycleDate(2026, 3, 5)))

        val day2 = CycleCalculator.computeSnapshot(CycleDate(2026, 3, 2), periods, 28, 5)
        assertEquals(2, day2.currentCycleDay)
        assertEquals(CyclePhase.MENSTRUAL, day2.currentPhase)

        val day8 = CycleCalculator.computeSnapshot(CycleDate(2026, 3, 8), periods, 28, 5)
        assertEquals(8, day8.currentCycleDay)
        assertEquals(CyclePhase.FOLLICULAR, day8.currentPhase)

        val day14 = CycleCalculator.computeSnapshot(CycleDate(2026, 3, 14), periods, 28, 5)
        assertEquals(14, day14.currentCycleDay)
        assertEquals(CyclePhase.OVULATION, day14.currentPhase)
        assertTrue(day14.isInFertileWindow)

        val day22 = CycleCalculator.computeSnapshot(CycleDate(2026, 3, 22), periods, 28, 5)
        assertEquals(22, day22.currentCycleDay)
        assertEquals(CyclePhase.LUTEAL, day22.currentPhase)
        assertFalse(day22.isInFertileWindow)
    }

    @Test
    fun `calendar markers identify logged period, fertile window, ovulation, and predicted period`() {
        val start = CycleDate(2026, 3, 1)
        val periods = listOf(PeriodSpan(id = 1L, startDate = start, endDate = CycleDate(2026, 3, 5)))
        val snapshot = CycleCalculator.computeSnapshot(CycleDate(2026, 3, 10), periods, 28, 5)

        assertEquals(
            CalendarDayMarker.LOGGED_PERIOD,
            CycleCalculator.markerForDate(CycleDate(2026, 3, 3), periods, emptyMap(), snapshot)
        )
        assertEquals(
            CalendarDayMarker.OVULATION_DAY,
            CycleCalculator.markerForDate(CycleDate(2026, 3, 14), periods, emptyMap(), snapshot)
        )
        assertEquals(
            CalendarDayMarker.FERTILE_WINDOW,
            CycleCalculator.markerForDate(CycleDate(2026, 3, 12), periods, emptyMap(), snapshot)
        )
        assertEquals(
            CalendarDayMarker.PREDICTED_PERIOD,
            CycleCalculator.markerForDate(CycleDate(2026, 3, 29), periods, emptyMap(), snapshot)
        )
    }

    @Test
    fun `pin hashing verifies correct 4-digit pin and rejects wrong pin`() {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin("2580", salt)

        assertTrue(PinHasher.verify("2580", salt, hash))
        assertFalse(PinHasher.verify("1234", salt, hash))
    }
}
