package com.midroid.prayertimes

import com.midroid.prayertimes.data.Cities
import com.midroid.prayertimes.domain.CalcSettings
import com.midroid.prayertimes.domain.HijriDay
import com.midroid.prayertimes.domain.Kind
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerEngine
import com.midroid.prayertimes.domain.Ramadan
import com.midroid.prayertimes.domain.RamadanTarget
import com.midroid.prayertimes.domain.Schedule
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class RamadanTest {
    private val p = Cities.default
    private val z = ZoneId.of("Asia/Muscat")
    private val s = CalcSettings()

    @Test fun isRamadanMonth() {
        assertTrue(Ramadan.isRamadan(HijriDay(1, 9, 1447)))
        assertTrue(Ramadan.isRamadan(HijriDay(29, 9, 1447)))
        assertFalse(Ramadan.isRamadan(HijriDay(30, 8, 1447)))
        assertFalse(Ramadan.isRamadan(HijriDay(1, 10, 1447)))
    }

    @Test fun imsakIsFajrMinusOffset() {
        val fajr = PrayerEngine.day(p, LocalDate.of(2026, 2, 20), s)[Prayer.FAJR]
        assertEquals(fajr.minusMinutes(10), Ramadan.imsak(fajr, 10))
        assertEquals(fajr.minusMinutes(15), Ramadan.imsak(fajr, 15))
        assertEquals(fajr, Ramadan.imsak(fajr, 0))
    }

    @Test fun countdownTargetBranches() {
        val day = PrayerEngine.day(p, LocalDate.of(2026, 2, 20), s)
        val next = PrayerEngine.day(p, LocalDate.of(2026, 2, 21), s)
        val imsak = Ramadan.imsak(day[Prayer.FAJR], 10)
        val iftar = day[Prayer.MAGHRIB]
        val imsakNext = Ramadan.imsak(next[Prayer.FAJR], 10)
        assertEquals(RamadanTarget.IMSAK to imsak, Ramadan.countdownTarget(imsak, iftar, imsakNext, imsak.minusMinutes(1)))
        assertEquals(RamadanTarget.IFTAR to iftar, Ramadan.countdownTarget(imsak, iftar, imsakNext, imsak))
        assertEquals(RamadanTarget.IFTAR to iftar, Ramadan.countdownTarget(imsak, iftar, imsakNext, iftar.minusMinutes(1)))
        assertEquals(RamadanTarget.IMSAK to imsakNext, Ramadan.countdownTarget(imsak, iftar, imsakNext, iftar))
        assertEquals(RamadanTarget.IMSAK to imsakNext, Ramadan.countdownTarget(imsak, iftar, imsakNext, iftar.plusHours(2)))
    }

    @Test fun activeDuringRamadan() {
        // 1 Ramadan 1447 (Umm al-Qura) = 18 Feb 2026
        val noon = ZonedDateTime.of(2026, 2, 20, 12, 0, 0, 0, z)
        val st = Ramadan.state(p, noon, s, 0, enabled = true, imsakOffsetMin = 10)
        assertTrue(st.active)
        val day = PrayerEngine.day(p, LocalDate.of(2026, 2, 20), s)
        assertEquals(day[Prayer.FAJR].minusMinutes(10), st.imsak)
        assertEquals(day[Prayer.MAGHRIB], st.iftar)
        assertEquals(RamadanTarget.IFTAR, st.targetKind)
        assertEquals(day[Prayer.MAGHRIB], st.targetAt)
        assertEquals(java.time.Duration.between(noon, day[Prayer.MAGHRIB]), st.remaining)
    }

    @Test fun afterMaghribCountsToNextImsak() {
        val night = ZonedDateTime.of(2026, 2, 20, 20, 0, 0, 0, z)
        val st = Ramadan.state(p, night, s, 0, enabled = true, imsakOffsetMin = 10)
        assertTrue(st.active)
        val nextFajr = PrayerEngine.day(p, LocalDate.of(2026, 2, 21), s)[Prayer.FAJR]
        assertEquals(RamadanTarget.IMSAK, st.targetKind)
        assertEquals(nextFajr.minusMinutes(10), st.targetAt)
    }

    @Test fun inactiveOutsideRamadanOrWhenDisabled() {
        val oct = ZonedDateTime.of(2026, 10, 16, 12, 0, 0, 0, z)
        assertFalse(Ramadan.state(p, oct, s, 0, enabled = true).active)
        val ramadan = ZonedDateTime.of(2026, 2, 20, 12, 0, 0, 0, z)
        assertFalse(Ramadan.state(p, ramadan, s, 0, enabled = false).active)
        // -1 day adjustment moves 18 Feb into Shaban
        assertFalse(Ramadan.state(p, ZonedDateTime.of(2026, 2, 18, 12, 0, 0, 0, z), s, -1, enabled = true).active)
        assertTrue(Ramadan.state(p, ZonedDateTime.of(2026, 2, 18, 12, 0, 0, 0, z), s, 0, enabled = true).active)
    }

    @Test fun imsakReminderScheduledOnlyInRamadan() {
        val ramadanNoon = ZonedDateTime.of(2026, 2, 20, 12, 0, 0, 0, z)
        val list = Schedule.upcoming(p, ramadanNoon, s, List(6) { com.midroid.prayertimes.domain.AlertMode.OFF },
            0, ramadan = true, imsakOffsetMin = 10, imsakReminderMin = 15)
        assertTrue(list.all { it.kind == Kind.IMSAK })
        assertTrue(list.isNotEmpty())
        val day = PrayerEngine.day(p, LocalDate.of(2026, 2, 20), s)
        val expected = day[Prayer.FAJR].minusMinutes(25)
        val first = list.first()
        assertEquals(Prayer.FAJR, first.prayer)
        // first upcoming imsak reminder: today 25 min before Fajr is past noon, so tomorrow's
        assertTrue(first.at.isAfter(ramadanNoon))
        assertTrue(list.all { it.requestCode in 0 until Schedule.MAX_CODES })
        assertEquals(list.size, list.map { it.requestCode }.toSet().size)

        // before Fajr the same-day reminder fires
        val early = Schedule.upcoming(p, day[Prayer.FAJR].minusMinutes(60), s,
            List(6) { com.midroid.prayertimes.domain.AlertMode.OFF }, 0,
            ramadan = true, imsakOffsetMin = 10, imsakReminderMin = 15)
        assertEquals(expected, early.first().at)

        // off switches: no imsak alerts
        assertTrue(Schedule.upcoming(p, ramadanNoon, s, List(6) { com.midroid.prayertimes.domain.AlertMode.OFF }, 0).none { it.kind == Kind.IMSAK })
        assertTrue(Schedule.upcoming(p, ramadanNoon, s, List(6) { com.midroid.prayertimes.domain.AlertMode.OFF }, 0,
            ramadan = true, imsakReminderMin = 0).none { it.kind == Kind.IMSAK })
        assertTrue(Schedule.upcoming(p, ramadanNoon, s, List(6) { com.midroid.prayertimes.domain.AlertMode.OFF }, 0,
            ramadan = true, imsakReminderMin = null).none { it.kind == Kind.IMSAK })
    }
}
