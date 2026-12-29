package com.midroid.prayertimes

import com.midroid.prayertimes.data.Cities
import com.midroid.prayertimes.domain.AlertMode
import com.midroid.prayertimes.domain.CalcSettings
import com.midroid.prayertimes.domain.Iqama
import com.midroid.prayertimes.domain.Kind
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerEngine
import com.midroid.prayertimes.domain.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class IqamaTest {
    private val z = ZoneId.of("Asia/Muscat")
    private val adhan = ZonedDateTime.of(2026, 12, 29, 5, 30, 0, 0, z)

    @Test fun iqamaTimeAddsOffset() {
        assertEquals(adhan.plusMinutes(25), Iqama.iqamaTime(adhan, 25))
        assertEquals(adhan, Iqama.iqamaTime(adhan, 0))
    }

    @Test fun alertAtIqamaWhenNoReminder() {
        assertEquals(adhan.plusMinutes(20), Iqama.alertTime(adhan, 20, 0))
    }

    @Test fun alertBeforeIqamaWithReminder() {
        assertEquals(adhan.plusMinutes(15), Iqama.alertTime(adhan, 20, 5))
    }

    @Test fun noAlertWhenOffsetZeroOrReminderTooLong() {
        assertNull(Iqama.alertTime(adhan, 0, 0))
        assertNull(Iqama.alertTime(adhan, 5, 5))
        assertNull(Iqama.alertTime(adhan, 5, 10))
    }

    @Test fun scheduleArmsIqamaPerPrayer() {
        val p = Cities.default; val s = CalcSettings()
        val now = ZonedDateTime.of(2026, 10, 16, 3, 0, 0, 0, z)
        val offsets = MutableList(6) { 0 }; offsets[Prayer.MAGHRIB.ordinal] = 15
        val list = Schedule.upcoming(p, now, s, List(6) { AlertMode.OFF }, 0, iqamaOffsets = offsets)
        val iqamas = list.filter { it.kind == Kind.IQAMA }
        assertTrue(iqamas.isNotEmpty())
        assertTrue(iqamas.all { it.prayer == Prayer.MAGHRIB })
        val maghrib = PrayerEngine.day(p, now.toLocalDate(), s)[Prayer.MAGHRIB]
        assertEquals(maghrib.plusMinutes(15), iqamas.first().at)
        assertEquals(list.size, list.map { it.requestCode }.toSet().size)
        assertTrue(list.all { it.requestCode in 0 until Schedule.MAX_CODES })
    }

    @Test fun scheduleIqamaReminderShiftsEarlier() {
        val p = Cities.default; val s = CalcSettings()
        val now = ZonedDateTime.of(2026, 10, 16, 3, 0, 0, 0, z)
        val offsets = MutableList(6) { 0 }; offsets[Prayer.FAJR.ordinal] = 30
        val list = Schedule.upcoming(p, now, s, List(6) { AlertMode.OFF }, 0,
            iqamaOffsets = offsets, iqamaRemindMin = 10)
        val fajr = PrayerEngine.day(p, now.toLocalDate(), s)[Prayer.FAJR]
        val first = list.first { it.kind == Kind.IQAMA }
        assertEquals(fajr.plusMinutes(20), first.at)
    }

    @Test fun scheduleWithoutIqamaHasNoIqamaAlerts() {
        val p = Cities.default; val s = CalcSettings()
        val now = ZonedDateTime.of(2026, 10, 16, 3, 0, 0, 0, z)
        val list = Schedule.upcoming(p, now, s, List(6) { AlertMode.ADHAN }, 0)
        assertTrue(list.none { it.kind == Kind.IQAMA })
    }
}
