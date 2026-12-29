package com.midroid.prayertimes

import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerLog
import com.midroid.prayertimes.domain.PrayerMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerLogTest {
    private val today: LocalDate = LocalDate.of(2026, 12, 29)
    private fun full(mark: PrayerMark = PrayerMark.ON_TIME): Map<Prayer, PrayerMark> =
        PrayerLog.PRAYERS.associateWith { mark }

    @Test fun completeNeedsAllFive() {
        assertTrue(PrayerLog.isComplete(full()))
        assertTrue(PrayerLog.isComplete(full(PrayerMark.QADA)))
        assertFalse(PrayerLog.isComplete(full() - Prayer.ISHA))
        assertFalse(PrayerLog.isComplete(emptyMap()))
    }

    @Test fun streakCountsBackFromToday() {
        val marks = mapOf(today to full(), today.minusDays(1) to full(), today.minusDays(2) to full(PrayerMark.QADA))
        assertEquals(3, PrayerLog.streak(marks, emptySet(), today))
    }

    @Test fun incompleteTodayDoesNotBreakStreak() {
        val marks = mapOf(today.minusDays(1) to full(), today.minusDays(2) to full())
        assertEquals(2, PrayerLog.streak(marks, emptySet(), today))
    }

    @Test fun gapBreaksStreak() {
        val marks = mapOf(today to full(), today.minusDays(2) to full())
        assertEquals(1, PrayerLog.streak(marks, emptySet(), today))
    }

    @Test fun excusedDayBridgesStreak() {
        val marks = mapOf(today to full(), today.minusDays(2) to full())
        assertEquals(3, PrayerLog.streak(marks, setOf(today.minusDays(1)), today))
    }

    @Test fun excusedTodayCounts() {
        val marks = mapOf(today.minusDays(1) to full())
        assertEquals(2, PrayerLog.streak(marks, setOf(today), today))
    }

    @Test fun qadaDebtMovesBothWays() {
        assertEquals(4, PrayerLog.applyDebt(5, PrayerMark.ON_TIME, PrayerMark.QADA))
        assertEquals(6, PrayerLog.applyDebt(5, PrayerMark.QADA, PrayerMark.NONE))
        assertEquals(5, PrayerLog.applyDebt(5, PrayerMark.NONE, PrayerMark.ON_TIME))
        assertEquals(0, PrayerLog.applyDebt(0, PrayerMark.ON_TIME, PrayerMark.QADA))
    }

    @Test fun cycleOrder() {
        assertEquals(PrayerMark.ON_TIME, PrayerLog.next(PrayerMark.NONE))
        assertEquals(PrayerMark.QADA, PrayerLog.next(PrayerMark.ON_TIME))
        assertEquals(PrayerMark.NONE, PrayerLog.next(PrayerMark.QADA))
    }
}
