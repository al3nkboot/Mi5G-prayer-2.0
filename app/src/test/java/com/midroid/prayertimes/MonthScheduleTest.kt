package com.midroid.prayertimes

import com.midroid.prayertimes.data.Cities
import com.midroid.prayertimes.domain.CalcSettings
import com.midroid.prayertimes.domain.Hijri
import com.midroid.prayertimes.domain.MonthSchedule
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerEngine
import org.junit.Assert.*
import org.junit.Test
import java.time.YearMonth

class MonthScheduleTest {
    private val p = Cities.default
    private val s = CalcSettings()

    @Test fun rowCountMatchesMonthLengthAndDatesSequential() {
        for (m in listOf(YearMonth.of(2026, 2), YearMonth.of(2026, 4), YearMonth.of(2026, 10))) {
            val rows = MonthSchedule.rows(p, m, s, 0)
            assertEquals(m.lengthOfMonth(), rows.size)
            rows.forEachIndexed { i, r -> assertEquals(m.atDay(i + 1), r.date) }
        }
        assertEquals(28, MonthSchedule.rows(p, YearMonth.of(2026, 2), s, 0).size)
    }

    @Test fun timesAndHijriMatchSingleDay() {
        val m = YearMonth.of(2026, 10)
        val rows = MonthSchedule.rows(p, m, s, 0)
        val r16 = rows.first { it.date.dayOfMonth == 16 }
        assertEquals(PrayerEngine.day(p, r16.date, s).times, r16.times)
        assertEquals(Hijri.of(r16.date, 0), r16.hijri)
        // all six prayers present and ordered
        assertEquals(Prayer.entries.toList(), r16.times.keys.toList())
        for (r in rows) for (pv in Prayer.entries) assertNotNull(r.times[pv])
    }

    @Test fun hijriAdjustApplies() {
        val m = YearMonth.of(2026, 2)
        val base = MonthSchedule.rows(p, m, s, 0)
        val shifted = MonthSchedule.rows(p, m, s, 1)
        assertEquals(Hijri.of(base[0].date, 1), shifted[0].hijri)
        assertNotEquals(base[0].hijri, shifted[0].hijri)
    }

    @Test fun timesMonotonicWithinRow() {
        val rows = MonthSchedule.rows(p, YearMonth.of(2026, 2), s, 0)
        for (r in rows) {
            val t = Prayer.entries.map { r.times.getValue(it) }
            assertEquals(t.sorted(), t)
        }
    }
}
