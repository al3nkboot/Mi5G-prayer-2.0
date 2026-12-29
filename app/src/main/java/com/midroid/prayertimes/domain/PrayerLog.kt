package com.midroid.prayertimes.domain

import java.time.LocalDate

/** How one prayer was recorded in the daily log. */
enum class PrayerMark { NONE, ON_TIME, QADA }

/**
 * Pure logic of the prayer log (feature: سجل الصلاة وعدّادات القضاء).
 * The five obligatory prayers are tracked; Sunrise is not a prayer to log or make up.
 * A day counts as complete when all five are marked (on time or qada), and an excused
 * day (يوم عذر) also counts, so a legitimate excuse never breaks the streak.
 */
object PrayerLog {
    val PRAYERS: List<Prayer> = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

    fun isComplete(marks: Map<Prayer, PrayerMark>): Boolean =
        PRAYERS.all { (marks[it] ?: PrayerMark.NONE) != PrayerMark.NONE }

    /**
     * Consecutive complete days ending today. A today that is not complete yet does not
     * break the streak: counting then runs through yesterday.
     */
    fun streak(marks: Map<LocalDate, Map<Prayer, PrayerMark>>, excused: Set<LocalDate>, today: LocalDate): Int {
        var day = if (isComplete(marks[today].orEmpty()) || today in excused) today else today.minusDays(1)
        var n = 0
        while (isComplete(marks[day].orEmpty()) || day in excused) { n++; day = day.minusDays(1) }
        return n
    }

    /** Qada debt change when a mark moves from [old] to [new]: performing a qada prayer pays one off. */
    fun debtDelta(old: PrayerMark, new: PrayerMark): Int =
        (if (old == PrayerMark.QADA) 1 else 0) - (if (new == PrayerMark.QADA) 1 else 0)

    fun applyDebt(debt: Int, old: PrayerMark, new: PrayerMark): Int =
        (debt + debtDelta(old, new)).coerceAtLeast(0)

    /** Tap cycle: unmarked -> on time -> qada -> unmarked. */
    fun next(mark: PrayerMark): PrayerMark = when (mark) {
        PrayerMark.NONE -> PrayerMark.ON_TIME
        PrayerMark.ON_TIME -> PrayerMark.QADA
        PrayerMark.QADA -> PrayerMark.NONE
    }
}
