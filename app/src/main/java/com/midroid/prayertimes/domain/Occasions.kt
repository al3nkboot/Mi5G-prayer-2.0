package com.midroid.prayertimes.domain

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoUnit

/**
 * Hijri occasions & sunnah calendar: the fixed dates of the Hijri year with a countdown
 * and advance reminders. Pure logic on the app's existing Hijri conversion (Umm al-Qura
 * via [Hijri] + the user's ±day adjustment), so every date shown or reminded about moves
 * with the same adjustment the rest of the app uses.
 *
 * A period occasion (six of Shawwal, ten of Dhul-Hijjah, Tashreeq, the odd nights of
 * Ramadan) spans [dayStart]..[dayEnd] of its month; single-day occasions have dayStart == dayEnd.
 * [fasting] only marks that fasting is commonly recommended then — descriptive, no fatwa.
 */
enum class OccasionId(val month: Int, val dayStart: Int, val dayEnd: Int, val fasting: Boolean) {
    NEW_YEAR(1, 1, 1, false),
    TASUA(1, 9, 9, true),
    ASHURA(1, 10, 10, true),
    MAWLID(3, 12, 12, false),
    ISRA_MIRAJ(7, 27, 27, false),
    MID_SHABAN(8, 15, 15, false),
    RAMADAN_START(9, 1, 1, false),
    LAYLAT_QADR(9, 21, 29, false),
    EID_FITR(10, 1, 1, false),
    SHAWWAL_SIX(10, 2, 30, true),
    DHUL_HIJJAH_TEN(12, 1, 9, true),
    ARAFAH(12, 9, 9, true),
    EID_ADHA(12, 10, 10, false),
    TASHREEQ(12, 11, 13, false),
}

/** One concrete occurrence: Gregorian [start]..[end] (inclusive) in Hijri year [hijriYear]. */
data class Occasion(val id: OccasionId, val hijriYear: Int, val start: LocalDate, val end: LocalDate) {
    val period: Boolean get() = id.dayEnd > id.dayStart
    fun daysUntil(today: LocalDate): Long = ChronoUnit.DAYS.between(today, start).coerceAtLeast(0)
    fun isOngoing(today: LocalDate): Boolean = !today.isBefore(start) && !today.isAfter(end)
}

object Occasions {
    /**
     * Gregorian date whose adjusted Hijri date is (year, month, day): [Hijri.of] adds the
     * adjustment before converting, so the inverse subtracts it.
     */
    fun dateOf(year: Int, month: Int, day: Int, hijriAdjust: Int): LocalDate =
        LocalDate.from(HijrahDate.of(year, month, day)).minusDays(hijriAdjust.toLong())

    fun occurrence(id: OccasionId, hijriYear: Int, hijriAdjust: Int): Occasion {
        // a 29-day month has no 30th (six of Shawwal): clamp the period end to the month length
        val lastDay = HijrahDate.of(hijriYear, id.month, 1).lengthOfMonth()
        return Occasion(
            id, hijriYear,
            dateOf(hijriYear, id.month, id.dayStart, hijriAdjust),
            dateOf(hijriYear, id.month, minOf(id.dayEnd, lastDay), hijriAdjust),
        )
    }

    /** The next occurrence of every occasion (ongoing periods included), sorted by start — one Hijri year of calendar. */
    fun upcoming(today: LocalDate, hijriAdjust: Int): List<Occasion> {
        val year = Hijri.of(today, hijriAdjust).year
        return OccasionId.entries.map { id ->
            (year - 1..year + 1).map { occurrence(id, it, hijriAdjust) }
                .first { !it.end.isBefore(today) }
        }.sortedWith(compareBy({ it.start }, { it.id.ordinal }))
    }

    /** The soonest occasion that has not ended yet (an ongoing period counts as next). */
    fun next(today: LocalDate, hijriAdjust: Int): Occasion = upcoming(today, hijriAdjust).first()

    /** True when the app's current Hijri day (Maghrib-based) is the first day of [o]. */
    fun isTonight(hijriNow: HijriDay, o: Occasion): Boolean =
        hijriNow.year == o.hijriYear && hijriNow.month == o.id.month && hijriNow.day == o.id.dayStart

    /** Occasions whose first day is exactly [date] — drives the day-before / on-the-day reminders. */
    fun startingOn(date: LocalDate, hijriAdjust: Int): List<Occasion> {
        val h = Hijri.of(date, hijriAdjust)
        return OccasionId.entries
            .filter { it.month == h.month && it.dayStart == h.day }
            .map { occurrence(it, h.year, hijriAdjust) }
    }
}
