package com.midroid.prayertimes.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime

/** One calendar row: Gregorian date, Hijri date (with user adjustment), all six times. */
data class MonthRow(val date: LocalDate, val hijri: HijriDay, val times: Map<Prayer, ZonedDateTime>)

/** Pure month-table builder (no Android types) so it can be unit-tested. */
object MonthSchedule {
    fun rows(place: Place, month: YearMonth, calc: CalcSettings, hijriAdjust: Int): List<MonthRow> {
        val out = ArrayList<MonthRow>(month.lengthOfMonth())
        for (d in 1..month.lengthOfMonth()) {
            val date = month.atDay(d)
            val day = PrayerEngine.day(place, date, calc)
            out += MonthRow(date, Hijri.of(date, hijriAdjust), day.times)
        }
        return out
    }
}
