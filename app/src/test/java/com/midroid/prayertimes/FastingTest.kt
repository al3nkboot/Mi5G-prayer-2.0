package com.midroid.prayertimes

import com.midroid.prayertimes.data.Cities
import com.midroid.prayertimes.domain.AlertMode
import com.midroid.prayertimes.domain.CalcSettings
import com.midroid.prayertimes.domain.Fasting
import com.midroid.prayertimes.domain.Fasting.FastKind
import com.midroid.prayertimes.domain.Hijri
import com.midroid.prayertimes.domain.Kind
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerEngine
import com.midroid.prayertimes.domain.Schedule
import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class FastingTest {
    private val p = Cities.default; private val z = ZoneId.of("Asia/Muscat"); private val s = CalcSettings()

    @Test fun whiteDays() {
        // 13/14/15 Jumada al-Ula 1448 (Umm al-Qura)
        assertEquals(FastKind.WHITE_DAYS, Fasting.forDate(LocalDate.of(2026, 10, 24), 0))
        assertEquals(FastKind.WHITE_DAYS, Fasting.forDate(LocalDate.of(2026, 10, 25), 0))
        assertEquals(FastKind.WHITE_DAYS, Fasting.forDate(LocalDate.of(2026, 10, 26), 0))
        // day before / after are not white
        assertNull(Fasting.forDate(LocalDate.of(2026, 10, 23), 0))
        assertNull(Fasting.forDate(LocalDate.of(2026, 10, 27), 0))
    }

    @Test fun mondayThursday() {
        assertEquals(FastKind.WEEKLY, Fasting.forDate(LocalDate.of(2026, 10, 19), 0)) // Monday
        assertEquals(FastKind.WEEKLY, Fasting.forDate(LocalDate.of(2026, 10, 22), 0)) // Thursday
        assertNull(Fasting.forDate(LocalDate.of(2026, 10, 21), 0)) // Wednesday
    }

    @Test fun neverDuringRamadan() {
        assertNull(Fasting.forDate(LocalDate.of(2026, 2, 20), 0)) // Friday in Ramadan
        assertNull(Fasting.forDate(LocalDate.of(2026, 3, 16), 0)) // Monday 27 Ramadan
        // evening-before shift is also suppressed when tomorrow is Ramadan
        assertNull(Fasting.shouldRemind(LocalDate.of(2026, 2, 19), 0, whiteOn = true, weeklyOn = true))
        assertNull(Fasting.shouldRemind(LocalDate.of(2026, 3, 15), 0, whiteOn = false, weeklyOn = true))
    }

    @Test fun forbiddenFastingDays() {
        // 11 Dhul-Hijjah 1447 (Thursday) is during Eid al-Adha
        assertNull(Fasting.forDate(LocalDate.of(2026, 5, 28), 0))
        // 13 Dhul-Hijjah 1447 (Saturday) would be a white day but falls in the days of Tashreeq
        assertNull(Fasting.forDate(LocalDate.of(2026, 5, 30), 0))
    }

    @Test fun forbiddenFastingDaysAcrossThreeYears() {
        var date = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2028, 12, 31)
        while (!date.isAfter(end)) {
            val h = Hijri.of(date, 0)
            val forbidden = (h.month == 10 && h.day == 1) || (h.month == 12 && h.day in 10..13)
            val kind = Fasting.forDate(date, 0)
            when {
                forbidden -> assertNull("$date (${h.day}/${h.month}) is forbidden", kind)
                h.month == 9 -> assertNull("$date is in Ramadan", kind)
                h.day in 13..15 -> assertEquals("$date (${h.day}/${h.month}) is a white day", FastKind.WHITE_DAYS, kind)
                date.dayOfWeek == DayOfWeek.MONDAY || date.dayOfWeek == DayOfWeek.THURSDAY ->
                    assertEquals("$date is a Monday/Thursday", FastKind.WEEKLY, kind)
                else -> assertNull("$date is not a fast day", kind)
            }
            date = date.plusDays(1)
        }
    }

    @Test fun eveningBeforeShift() {
        // white days 24-26 Oct: remind on the evenings of 23/24/25
        assertEquals(FastKind.WHITE_DAYS, Fasting.shouldRemind(LocalDate.of(2026, 10, 23), 0, whiteOn = true, weeklyOn = false))
        assertEquals(FastKind.WHITE_DAYS, Fasting.shouldRemind(LocalDate.of(2026, 10, 25), 0, whiteOn = true, weeklyOn = false))
        assertNull(Fasting.shouldRemind(LocalDate.of(2026, 10, 26), 0, whiteOn = true, weeklyOn = false))
        // weekly: Thursday 22 Oct -> remind on Wednesday evening
        assertEquals(FastKind.WEEKLY, Fasting.shouldRemind(LocalDate.of(2026, 10, 21), 0, whiteOn = false, weeklyOn = true))
        assertNull(Fasting.shouldRemind(LocalDate.of(2026, 10, 20), 0, whiteOn = false, weeklyOn = true))
    }

    @Test fun switchesGateEachKind() {
        // tomorrow (24 Oct) is a white-day Saturday: weekly-only switch stays silent
        assertNull(Fasting.shouldRemind(LocalDate.of(2026, 10, 23), 0, whiteOn = false, weeklyOn = true))
        // tomorrow (22 Oct) is a plain Thursday: white-only switch stays silent
        assertNull(Fasting.shouldRemind(LocalDate.of(2026, 10, 21), 0, whiteOn = true, weeklyOn = false))
        // both off: never
        assertNull(Fasting.shouldRemind(LocalDate.of(2026, 10, 23), 0, whiteOn = false, weeklyOn = false))
    }

    @Test fun whiteAndMondayOverlap() {
        // 26 Oct is both the 15th and a Monday: white wins when both switches are on ...
        assertEquals(FastKind.WHITE_DAYS, Fasting.forDate(LocalDate.of(2026, 10, 26), 0))
        // ... but the weekly-only switch still fires for it
        assertEquals(FastKind.WEEKLY, Fasting.shouldRemind(LocalDate.of(2026, 10, 25), 0, whiteOn = false, weeklyOn = true))
    }

    @Test fun hijriAdjustmentHonored() {
        assertNull(Fasting.forDate(LocalDate.of(2026, 10, 23), 0)) // 12th
        assertEquals(FastKind.WHITE_DAYS, Fasting.forDate(LocalDate.of(2026, 10, 23), 1)) // +1 -> 13th
    }

    @Test fun scheduledEveningBeforeAtIshaPlusOffset() {
        // Friday 23 Oct noon: the rolling window is 2 days, so the evenings of 23 and 24 fit -> 2 FASTING alerts
        val now = ZonedDateTime.of(2026, 10, 23, 12, 0, 0, 0, z)
        val list = Schedule.upcoming(p, now, s, List(6) { AlertMode.OFF }, 0,
            fastWhite = true, fastAfterIshaMin = 30)
        assertEquals(2, list.size)
        assertTrue(list.all { it.kind == Kind.FASTING })
        val isha23 = PrayerEngine.day(p, LocalDate.of(2026, 10, 23), s)[Prayer.ISHA]
        assertEquals(isha23.plusMinutes(30), list.first().at)
        assertEquals(list.size, list.map { it.requestCode }.toSet().size)
        assertTrue(list.all { it.requestCode in 0 until Schedule.MAX_CODES })
        // switches off (or null offset): no FASTING alerts
        assertTrue(Schedule.upcoming(p, now, s, List(6) { AlertMode.OFF }, 0).none { it.kind == Kind.FASTING })
        assertTrue(Schedule.upcoming(p, now, s, List(6) { AlertMode.OFF }, 0, fastWhite = true).none { it.kind == Kind.FASTING })
    }

    @Test fun fridayReminderAtNine() {
        // Thursday noon -> Friday 09:00 alert within the window
        val thu = ZonedDateTime.of(2026, 10, 22, 12, 0, 0, 0, z)
        val list = Schedule.upcoming(p, thu, s, List(6) { AlertMode.OFF }, 0, fridayMinutes = 540)
        assertEquals(listOf(Kind.FRIDAY), list.map { it.kind }.distinct())
        assertEquals(1, list.size)
        assertEquals(ZonedDateTime.of(2026, 10, 23, 9, 0, 0, 0, z), list.first().at)
        // Friday 10:00 -> today's 09:00 passed, next Friday outside the window
        val fri = ZonedDateTime.of(2026, 10, 23, 10, 0, 0, 0, z)
        assertTrue(Schedule.upcoming(p, fri, s, List(6) { AlertMode.OFF }, 0, fridayMinutes = 540).none { it.kind == Kind.FRIDAY })
        // off: none
        assertTrue(Schedule.upcoming(p, thu, s, List(6) { AlertMode.OFF }, 0).none { it.kind == Kind.FRIDAY })
        assertTrue(list.all { it.requestCode in 0 until Schedule.MAX_CODES })
    }
}
