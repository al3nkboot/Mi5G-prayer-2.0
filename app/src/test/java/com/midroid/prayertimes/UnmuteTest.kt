package com.midroid.prayertimes

import com.midroid.prayertimes.data.Cities
import com.midroid.prayertimes.domain.AlertMode
import com.midroid.prayertimes.domain.CalcSettings
import com.midroid.prayertimes.domain.Kind
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerEngine
import com.midroid.prayertimes.domain.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class UnmuteTest {
    private val z = ZoneId.of("Asia/Muscat")

    @Test fun scheduleArmsUnmutePerPrayer() {
        val p = Cities.default; val s = CalcSettings()
        val now = ZonedDateTime.of(2026, 10, 16, 3, 0, 0, 0, z)
        val mins = MutableList(6) { 0 }; mins[Prayer.ASR.ordinal] = 45
        val list = Schedule.upcoming(p, now, s, List(6) { AlertMode.OFF }, 0, unmuteMin = mins)
        val unmutes = list.filter { it.kind == Kind.UNMUTE }
        assertTrue(unmutes.isNotEmpty())
        assertTrue(unmutes.all { it.prayer == Prayer.ASR })
        val asr = PrayerEngine.day(p, now.toLocalDate(), s)[Prayer.ASR]
        assertEquals(asr.plusMinutes(45), unmutes.first().at)
        assertEquals(list.size, list.map { it.requestCode }.toSet().size)
        assertTrue(list.all { it.requestCode in 0 until Schedule.MAX_CODES })
    }

    @Test fun noUnmuteWhenOffOrNull() {
        val p = Cities.default; val s = CalcSettings()
        val now = ZonedDateTime.of(2026, 10, 16, 3, 0, 0, 0, z)
        assertTrue(Schedule.upcoming(p, now, s, List(6) { AlertMode.ADHAN }, 0).none { it.kind == Kind.UNMUTE })
        assertTrue(Schedule.upcoming(p, now, s, List(6) { AlertMode.ADHAN }, 0, unmuteMin = List(6) { 0 }).none { it.kind == Kind.UNMUTE })
    }

    @Test fun allKindsTogetherKeepUniqueCodes() {
        val p = Cities.default; val s = CalcSettings()
        val now = ZonedDateTime.of(2026, 10, 16, 3, 0, 0, 0, z)
        val offsets = List(6) { 20 }; val unmute = List(6) { 30 }
        val list = Schedule.upcoming(p, now, s, List(6) { AlertMode.ADHAN }, 10,
            silence = true, adhkarAm = 30, adhkarPm = 30,
            iqamaOffsets = offsets, iqamaRemindMin = 5, unmuteMin = unmute)
        assertEquals(list.size, list.map { it.requestCode }.toSet().size)
        assertTrue(list.all { it.requestCode in 0 until Schedule.MAX_CODES })
        assertTrue(list.any { it.kind == Kind.IQAMA })
        assertTrue(list.any { it.kind == Kind.UNMUTE })
    }
}
