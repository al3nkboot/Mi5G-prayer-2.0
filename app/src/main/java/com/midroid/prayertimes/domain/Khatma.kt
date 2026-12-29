package com.midroid.prayertimes.domain

import java.time.LocalDate
import kotlin.math.ceil

/**
 * Pure logic of the lightweight khatma plan (feature: خطة ختمة خفيفة).
 * No mushaf is bundled: the plan only tracks page progress against the standard
 * 604-page mushaf pagination. The user picks a daily amount in pages and logs the
 * day's portion with one tap; the expected finish date follows from what remains.
 */
object Khatma {
    const val TOTAL_PAGES = 604
    const val MIN_DAILY = 1
    const val MAX_DAILY = 60
    const val DEFAULT_DAILY = 5

    fun clampDaily(pages: Int): Int = pages.coerceIn(MIN_DAILY, MAX_DAILY)

    fun progressPercent(readPages: Int): Int =
        (readPages.coerceIn(0, TOTAL_PAGES) * 100) / TOTAL_PAGES

    fun remainingPages(readPages: Int): Int = (TOTAL_PAGES - readPages).coerceAtLeast(0)

    fun isDone(readPages: Int): Boolean = readPages >= TOTAL_PAGES

    /** Days of reading still needed at [daily] pages a day (0 when finished). */
    fun daysNeeded(readPages: Int, daily: Int): Int {
        val rem = remainingPages(readPages)
        if (rem == 0) return 0
        return ceil(rem.toDouble() / clampDaily(daily)).toInt()
    }

    /**
     * Expected finish date: if today's portion is still unread, finishing takes
     * [daysNeeded] days starting today, so the last day is today + daysNeeded - 1.
     */
    fun expectedFinish(readPages: Int, daily: Int, today: LocalDate): LocalDate? {
        val n = daysNeeded(readPages, daily)
        return if (n == 0) null else today.plusDays((n - 1).toLong())
    }

    /** Pages after logging one daily portion (never beyond the end of the mushaf). */
    fun afterDailyPortion(readPages: Int, daily: Int): Int =
        (readPages + clampDaily(daily)).coerceAtMost(TOTAL_PAGES)
}
