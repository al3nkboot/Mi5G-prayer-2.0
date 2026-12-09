package com.midroid.prayertimes.domain

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Voluntary (sunnah) fasting reminders: the white days (13th–15th of every Hijri month)
 * and Monday/Thursday. Pure: the decision is a function of a Gregorian date plus the app's
 * Hijri adjustment (Umm al-Qura via [Hijri] + user ±1 day).
 *
 * Never fires on a forbidden fasting day: Ramadan, Eid al-Fitr (10/1), or Eid al-Adha and
 * the days of Tashreeq (12/10–13).
 *
 * The reminder always fires on the *evening before* the fast: [shouldRemind] takes the
 * evening's date and looks at the next day ([forDate] is the same check for the fast day itself).
 */
object Fasting {
    enum class FastKind { WHITE_DAYS, WEEKLY }

    /** What kind of fast day [date] is (null = not a fast day, Ramadan, or another forbidden fast day). */
    fun forDate(date: LocalDate, hijriAdjust: Int): FastKind? =
        shouldRemind(date.minusDays(1), hijriAdjust, whiteOn = true, weeklyOn = true)

    /**
     * @param today the evening on which the reminder would fire; the fast would be tomorrow.
     * @return the kind of tomorrow's fast, or null when there is nothing to remind about.
     */
    fun shouldRemind(today: LocalDate, hijriAdjust: Int, whiteOn: Boolean, weeklyOn: Boolean): FastKind? {
        if (!whiteOn && !weeklyOn) return null
        val tomorrow = today.plusDays(1)
        val h = Hijri.of(tomorrow, hijriAdjust)
        if (h.month == Ramadan.RAMADAN_MONTH) return null
        val forbidden = (h.month == 10 && h.day == 1) || (h.month == 12 && h.day in 10..13)
        if (forbidden) return null
        val white = whiteOn && h.day in 13..15
        val weekly = weeklyOn && (tomorrow.dayOfWeek == DayOfWeek.MONDAY || tomorrow.dayOfWeek == DayOfWeek.THURSDAY)
        return when {
            white -> FastKind.WHITE_DAYS
            weekly -> FastKind.WEEKLY
            else -> null
        }
    }
}
