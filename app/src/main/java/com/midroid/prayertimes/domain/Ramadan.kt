package com.midroid.prayertimes.domain

import java.time.Duration
import java.time.ZonedDateTime

/** Ramadan mode: auto-enabled when the (adjusted) Hijri date falls in Ramadan. */
enum class RamadanTarget { IFTAR, IMSAK }

data class RamadanState(
    /** false when the settings toggle is off or the Hijri month is not Ramadan */
    val active: Boolean,
    /** today's Fajr minus [imsakOffsetMin] */
    val imsak: ZonedDateTime,
    /** today's Maghrib = iftar */
    val iftar: ZonedDateTime,
    /** countdown target: iftar while fasting, next imsak after Maghrib (or before today's imsak) */
    val targetKind: RamadanTarget,
    val targetAt: ZonedDateTime,
    val remaining: Duration,
)

object Ramadan {
    const val RAMADAN_MONTH = 9
    const val DEFAULT_IMSAK_OFFSET_MIN = 10

    fun isRamadan(h: HijriDay): Boolean = h.month == RAMADAN_MONTH

    /** Imsak = Fajr minus adjustable minutes. */
    fun imsak(fajr: ZonedDateTime, offsetMin: Int): ZonedDateTime = fajr.minusMinutes(offsetMin.toLong())

    /**
     * Pure countdown target:
     * - before today's imsak -> today's imsak
     * - from imsak until Maghrib -> today's iftar (Maghrib)
     * - at/after Maghrib -> tomorrow's imsak
     */
    fun countdownTarget(todayImsak: ZonedDateTime, todayIftar: ZonedDateTime, tomorrowImsak: ZonedDateTime, now: ZonedDateTime): Pair<RamadanTarget, ZonedDateTime> =
        when {
            now.isBefore(todayImsak) -> RamadanTarget.IMSAK to todayImsak
            now.isBefore(todayIftar) -> RamadanTarget.IFTAR to todayIftar
            else -> RamadanTarget.IMSAK to tomorrowImsak
        }

    /**
     * Full state for the home card. Uses the app's Hijri date (Maghrib rollover + user adjustment).
     * @param enabled the Settings on/off switch; when false [active] is false but times are still computed.
     */
    fun state(
        place: Place,
        now: ZonedDateTime,
        calc: CalcSettings,
        hijriAdjust: Int,
        enabled: Boolean,
        imsakOffsetMin: Int = DEFAULT_IMSAK_OFFSET_MIN,
    ): RamadanState {
        val local = now.withZoneSameInstant(place.zoneId)
        val today = PrayerEngine.day(place, local.toLocalDate(), calc)
        val tomorrow = PrayerEngine.day(place, local.toLocalDate().plusDays(1), calc)
        val imsakToday = imsak(today[Prayer.FAJR], imsakOffsetMin)
        val iftarToday = today[Prayer.MAGHRIB]
        val imsakTomorrow = imsak(tomorrow[Prayer.FAJR], imsakOffsetMin)
        val (kind, at) = countdownTarget(imsakToday, iftarToday, imsakTomorrow, local)
        val hijri = Hijri.at(place, now, calc, hijriAdjust)
        return RamadanState(
            active = enabled && isRamadan(hijri),
            imsak = imsakToday,
            iftar = iftarToday,
            targetKind = kind,
            targetAt = at,
            remaining = Duration.between(local, at),
        )
    }
}
