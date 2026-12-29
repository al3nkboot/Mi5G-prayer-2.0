package com.midroid.prayertimes.domain

import java.time.ZonedDateTime

/**
 * «مسجدي»: iqama offsets from the adhan, per prayer, as kept by the user's usual masjid.
 * An offset of 0 disables that prayer's iqama. Pure time math so it can be unit-tested.
 */
object Iqama {
    /** Offset choices offered by the steppers, in minutes after the adhan. */
    val OFFSET_STEPS: List<Int> = (0..12).map { it * 5 }
    /** Reminder choices before the iqama, in minutes (0 = alert at iqama time itself). */
    val REMIND_STEPS: List<Int> = listOf(0, 5, 10, 15, 20)

    fun iqamaTime(adhan: ZonedDateTime, offsetMin: Int): ZonedDateTime = adhan.plusMinutes(offsetMin.toLong())

    /**
     * When the IQAMA alert fires: at iqama time, or [remindMin] minutes before it.
     * Null when the prayer has no iqama (offset 0) or the reminder would fall at/before
     * the adhan itself (offset too small for the chosen reminder).
     */
    fun alertTime(adhan: ZonedDateTime, offsetMin: Int, remindMin: Int): ZonedDateTime? {
        if (offsetMin <= 0) return null
        val at = iqamaTime(adhan, offsetMin).minusMinutes(remindMin.toLong())
        return if (at.isAfter(adhan)) at else null
    }
}
