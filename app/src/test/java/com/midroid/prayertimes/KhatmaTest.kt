package com.midroid.prayertimes

import com.midroid.prayertimes.domain.Khatma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class KhatmaTest {
    private val today: LocalDate = LocalDate.of(2026, 12, 29)

    @Test fun progressAndRemaining() {
        assertEquals(0, Khatma.progressPercent(0))
        assertEquals(50, Khatma.progressPercent(302))
        assertEquals(100, Khatma.progressPercent(604))
        assertEquals(100, Khatma.progressPercent(999))
        assertEquals(604, Khatma.remainingPages(0))
        assertEquals(0, Khatma.remainingPages(604))
    }

    @Test fun daysNeededRoundsUp() {
        assertEquals(121, Khatma.daysNeeded(0, 5))       // 604 / 5 = 120.8 -> 121
        assertEquals(1, Khatma.daysNeeded(600, 5))
        assertEquals(0, Khatma.daysNeeded(604, 5))
        assertEquals(604, Khatma.daysNeeded(0, 1))
    }

    @Test fun expectedFinishCountsFromToday() {
        assertEquals(today.plusDays(120), Khatma.expectedFinish(0, 5, today))
        assertEquals(today, Khatma.expectedFinish(600, 5, today))
        assertNull(Khatma.expectedFinish(604, 5, today))
    }

    @Test fun dailyPortionCapsAtEnd() {
        assertEquals(15, Khatma.afterDailyPortion(10, 5))
        assertEquals(604, Khatma.afterDailyPortion(602, 5))
    }

    @Test fun dailyClamp() {
        assertEquals(1, Khatma.clampDaily(0))
        assertEquals(60, Khatma.clampDaily(999))
        assertTrue(Khatma.isDone(604))
    }
}
