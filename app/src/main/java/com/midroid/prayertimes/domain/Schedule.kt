package com.midroid.prayertimes.domain

import java.time.ZonedDateTime

enum class AlertMode { OFF, SILENT, ADHAN }

/** PRAYER = adhan/silent alert, REMINDER = n minutes before, SILENCE = auto-silent start, ADHKAR = morning (Fajr) / evening (Asr) adhkar reminder, IMSAK = n minutes before imsak (Ramadan, anchored on Fajr), FASTING = evening-before voluntary-fast reminder (Isha + offset), FRIDAY = Friday daytime reminder, OCCASION = Hijri occasion reminder (evening before on Isha carrier, on-the-day morning on Fajr carrier), IQAMA = my-masjid iqama alert (at iqama time, or n minutes before it), UNMUTE = post-prayer reminder to restore the ringer after auto-silent */
enum class Kind { PRAYER, REMINDER, SILENCE, ADHKAR, IMSAK, FASTING, FRIDAY, OCCASION, IQAMA, UNMUTE }

data class Alert(val prayer: Prayer, val at: ZonedDateTime, val kind: Kind, val requestCode: Int) {
    val reminder get() = kind == Kind.REMINDER
}

/** Pure planning of the rolling alarm window (no Android types) so it can be unit-tested. */
object Schedule {
    const val WINDOW_DAYS = 2
    /** request codes are 0 until MAX_CODES; the scheduler cancels all of them before re-arming.
     *  Day stride is 96 so every (kind, prayer) pair fits: max in-day code = 9 * 8 + 5 = 77. */
    const val MAX_CODES = 3 * 96
    /** auto-silent starts this long after the prayer time, so the adhan (which skips when the ringer is not normal) starts first */
    const val SILENCE_DELAY_MIN = 1L

    fun code(dayOffset: Int, p: Prayer, kind: Kind) = dayOffset * 96 + kind.ordinal * 8 + p.ordinal

    /**
     * @param silence true = arm auto-silent for the five prayers
     * @param adhkarAm minutes after Fajr for the morning adhkar reminder, null = off
     * @param adhkarPm minutes after Asr for the evening adhkar reminder, null = off
     * @param ramadan true = arm the imsak reminder, but only on days whose Hijri month is Ramadan
     * @param imsakOffsetMin imsak = Fajr minus this many minutes
     * @param imsakReminderMin minutes before imsak, null/0 = off
     * @param hijriAdjust the app's Hijri date adjustment (drives the fasting calendar)
     * @param fastWhite/fastWeekly voluntary-fast reminder switches; both off = no FASTING alerts
     * @param fastAfterIshaMin evening-before anchor (Isha + this), null = off
     * @param fridayMinutes Friday reminder as minutes since midnight (e.g. 540 = 09:00), null = off
     * @param occasionEveMinutes evening-before occasion reminder as minutes since midnight (e.g. 1200 = 20:00), null = off.
     * Carrier [Prayer.ISHA]; the on-the-day reminder uses [Prayer.FAJR] so both can be armed for the same date.
     * @param occasionDayMinutes on-the-day occasion reminder as minutes since midnight (e.g. 540 = 09:00), null = off
     * @param iqamaOffsets «مسجدي» iqama offset per prayer (index = Prayer.ordinal, minutes after the adhan, 0 = none), null = feature off
     * @param iqamaRemindMin minutes before the iqama for the IQAMA alert (0 = at iqama time)
     * @param unmuteMin post-prayer unmute reminder per prayer (index = Prayer.ordinal, minutes after the prayer, 0 = off), null = feature off
     * @param sleepMinutes nightly sleep-adhkar reminder as minutes since midnight (e.g. 1320 = 22:00), null = off.
     * Uses the existing [Kind.ADHKAR] with [Prayer.ISHA] as the carrier so the request-code scheme is unchanged
     * (Fajr/Asr carriers stay 24/27 within the day; sleep is in-day code 29).
     */
    fun upcoming(place: Place, now: ZonedDateTime, calc: CalcSettings, modes: List<AlertMode>, reminderMinutes: Int, days: Int = WINDOW_DAYS,
                 silence: Boolean = false, adhkarAm: Int? = null, adhkarPm: Int? = null,
                 ramadan: Boolean = false, imsakOffsetMin: Int = Ramadan.DEFAULT_IMSAK_OFFSET_MIN, imsakReminderMin: Int? = null,
                 hijriAdjust: Int = 0,
                 fastWhite: Boolean = false, fastWeekly: Boolean = false, fastAfterIshaMin: Int? = null,
                 fridayMinutes: Int? = null, sleepMinutes: Int? = null,
                 occasionEveMinutes: Int? = null, occasionDayMinutes: Int? = null,
                 iqamaOffsets: List<Int>? = null, iqamaRemindMin: Int = 0,
                 unmuteMin: List<Int>? = null): List<Alert> {
        val local = now.withZoneSameInstant(place.zoneId)
        val out = mutableListOf<Alert>()
        fun add(p: Prayer, t: ZonedDateTime, k: Kind, off: Int) { if (t.isAfter(local)) out += Alert(p, t, k, code(off, p, k)) }
        for (off in 0..days) {
            val date = local.toLocalDate().plusDays(off.toLong())
            val d = PrayerEngine.day(place, date, calc)
            if (ramadan && Hijri.of(date, hijriAdjust).month == Ramadan.RAMADAN_MONTH && (imsakReminderMin ?: 0) > 0) {
                val imsak = Ramadan.imsak(d[Prayer.FAJR], imsakOffsetMin)
                add(Prayer.FAJR, imsak.minusMinutes(imsakReminderMin!!.toLong()), Kind.IMSAK, off)
            }
            if (fastAfterIshaMin != null && (fastWhite || fastWeekly) &&
                Fasting.shouldRemind(date, hijriAdjust, fastWhite, fastWeekly) != null) {
                add(Prayer.ISHA, d[Prayer.ISHA].plusMinutes(fastAfterIshaMin.toLong()), Kind.FASTING, off)
            }
            if (fridayMinutes != null && date.dayOfWeek == java.time.DayOfWeek.FRIDAY) {
                val at = java.time.ZonedDateTime.of(date, java.time.LocalTime.of(fridayMinutes / 60, fridayMinutes % 60), place.zoneId)
                add(Prayer.DHUHR, at, Kind.FRIDAY, off)
            }
            if (occasionEveMinutes != null && Occasions.startingOn(date.plusDays(1), hijriAdjust).isNotEmpty()) {
                val at = java.time.ZonedDateTime.of(date, java.time.LocalTime.of(occasionEveMinutes / 60, occasionEveMinutes % 60), place.zoneId)
                add(Prayer.ISHA, at, Kind.OCCASION, off)
            }
            if (occasionDayMinutes != null && Occasions.startingOn(date, hijriAdjust).isNotEmpty()) {
                val at = java.time.ZonedDateTime.of(date, java.time.LocalTime.of(occasionDayMinutes / 60, occasionDayMinutes % 60), place.zoneId)
                add(Prayer.FAJR, at, Kind.OCCASION, off)
            }
            if (sleepMinutes != null) {
                val at = java.time.ZonedDateTime.of(date, java.time.LocalTime.of(sleepMinutes / 60, sleepMinutes % 60), place.zoneId)
                add(Prayer.ISHA, at, Kind.ADHKAR, off)
            }
            for (p in Prayer.entries) {
                val t = d[p]
                if (iqamaOffsets != null && p != Prayer.SUNRISE) {
                    Iqama.alertTime(t, iqamaOffsets[p.ordinal], iqamaRemindMin)?.let { add(p, it, Kind.IQAMA, off) }
                }
                if (unmuteMin != null && p != Prayer.SUNRISE && unmuteMin[p.ordinal] > 0) {
                    add(p, t.plusMinutes(unmuteMin[p.ordinal].toLong()), Kind.UNMUTE, off)
                }
                if (silence && p != Prayer.SUNRISE) add(p, t.plusMinutes(SILENCE_DELAY_MIN), Kind.SILENCE, off)
                if (p == Prayer.FAJR && adhkarAm != null) add(p, t.plusMinutes(adhkarAm.toLong()), Kind.ADHKAR, off)
                if (p == Prayer.ASR && adhkarPm != null) add(p, t.plusMinutes(adhkarPm.toLong()), Kind.ADHKAR, off)
                if (modes[p.ordinal] == AlertMode.OFF) continue
                add(p, t, Kind.PRAYER, off)
                if (reminderMinutes > 0 && p != Prayer.SUNRISE) add(p, t.minusMinutes(reminderMinutes.toLong()), Kind.REMINDER, off)
            }
        }
        // keep a window of `days` x 24h from now
        val end = local.plusDays(days.toLong())
        return out.filter { !it.at.isAfter(end) }.sortedBy { it.at }
    }
}
