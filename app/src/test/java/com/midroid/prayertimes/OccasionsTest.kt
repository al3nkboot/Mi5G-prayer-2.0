package com.midroid.prayertimes

import com.midroid.prayertimes.data.Cities
import com.midroid.prayertimes.domain.AlertMode
import com.midroid.prayertimes.domain.CalcSettings
import com.midroid.prayertimes.domain.Hijri
import com.midroid.prayertimes.domain.HijriDay
import com.midroid.prayertimes.domain.Kind
import com.midroid.prayertimes.domain.OccasionId
import com.midroid.prayertimes.domain.Occasions
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.Schedule
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class OccasionsTest {
    // anchors from FastingTest: 2026-05-28 is 11 Dhul-Hijjah 1447, 2026-03-16 is 27 Ramadan 1447 (Umm al-Qura)
    @Test fun knownDates1447() {
        assertEquals(LocalDate.of(2026, 5, 27), Occasions.occurrence(OccasionId.EID_ADHA, 1447, 0).start)
        assertEquals(LocalDate.of(2026, 5, 26), Occasions.occurrence(OccasionId.ARAFAH, 1447, 0).start)
        val tashreeq = Occasions.occurrence(OccasionId.TASHREEQ, 1447, 0)
        assertEquals(LocalDate.of(2026, 5, 28), tashreeq.start)
        assertEquals(LocalDate.of(2026, 5, 30), tashreeq.end)
        assertEquals(LocalDate.of(2026, 5, 18), Occasions.occurrence(OccasionId.DHUL_HIJJAH_TEN, 1447, 0).start)
        assertEquals(LocalDate.of(2026, 2, 18), Occasions.occurrence(OccasionId.RAMADAN_START, 1447, 0).start)
        val qadr = Occasions.occurrence(OccasionId.LAYLAT_QADR, 1447, 0)
        assertEquals(LocalDate.of(2026, 3, 10), qadr.start)
        assertEquals(LocalDate.of(2026, 3, 18), qadr.end)
    }

    @Test fun everyOccasionRoundTripsThroughHijri() {
        for (adj in listOf(-1, 0, 1)) for (year in 1447..1450) for (id in OccasionId.entries) {
            val o = Occasions.occurrence(id, year, adj)
            val h = Hijri.of(o.start, adj)
            assertEquals("$id $year adj=$adj", Triple(id.dayStart, id.month, year), Triple(h.day, h.month, h.year))
            assertFalse(o.end.isBefore(o.start))
            // period end stays inside the same Hijri month (29-day months clamp)
            assertEquals(id.month, Hijri.of(o.end, adj).month)
        }
    }

    @Test fun adjustmentShiftsGregorianDate() {
        val base = Occasions.occurrence(OccasionId.ASHURA, 1448, 0).start
        assertEquals(base.minusDays(1), Occasions.occurrence(OccasionId.ASHURA, 1448, 1).start)
        assertEquals(base.plusDays(1), Occasions.occurrence(OccasionId.ASHURA, 1448, -1).start)
    }

    @Test fun upcomingCoversOneHijriYearSorted() {
        val today = LocalDate.of(2026, 12, 11)
        val list = Occasions.upcoming(today, 0)
        assertEquals(OccasionId.entries.size, list.size)
        assertEquals(OccasionId.entries.toSet(), list.map { it.id }.toSet())
        assertEquals(list.sortedBy { it.start }, list)
        assertTrue(list.all { !it.end.isBefore(today) })
        assertTrue(list.all { it.start.isBefore(today.plusDays(370)) })
    }

    @Test fun nextAndCountdownAcrossYearBoundary() {
        // the day before Eid al-Adha 1447: Arafah is today, Eid tomorrow
        val today = LocalDate.of(2026, 5, 26)
        val next = Occasions.next(today, 0)
        assertEquals(OccasionId.DHUL_HIJJAH_TEN, next.id) // ongoing period counts as next
        assertTrue(next.isOngoing(today)); assertEquals(0L, next.daysUntil(today))
        val eid = Occasions.upcoming(today, 0).first { it.id == OccasionId.EID_ADHA }
        assertEquals(1L, eid.daysUntil(today))
        // after Tashreeq ends, the next new year is the first occasion of 1448
        val after = Occasions.upcoming(LocalDate.of(2026, 5, 31), 0)
        assertEquals(1448, after.first { it.id == OccasionId.NEW_YEAR }.hijriYear)
        assertEquals(1448, after.first { it.id == OccasionId.EID_ADHA }.hijriYear)
    }

    @Test fun startingOnDrivesReminders() {
        assertEquals(listOf(OccasionId.ARAFAH), Occasions.startingOn(LocalDate.of(2026, 5, 26), 0).map { it.id })
        assertEquals(listOf(OccasionId.EID_ADHA), Occasions.startingOn(LocalDate.of(2026, 5, 27), 0).map { it.id })
        assertTrue(Occasions.startingOn(LocalDate.of(2026, 5, 25), 0).isEmpty())
        // with +1 adjustment the same occasions start a Gregorian day earlier
        assertEquals(listOf(OccasionId.ARAFAH), Occasions.startingOn(LocalDate.of(2026, 5, 25), 1).map { it.id })
    }

    @Test fun isTonightTrueOnOccasionStart() {
        val o = Occasions.occurrence(OccasionId.ARAFAH, 1447, 0)
        assertTrue(Occasions.isTonight(HijriDay(9, 12, 1447), o))
    }

    @Test fun isTonightFalseOnGregorianPreviousDay() {
        val o = Occasions.occurrence(OccasionId.ARAFAH, 1447, 0)
        assertFalse(Occasions.isTonight(Hijri.of(o.start.minusDays(1), 0), o))
    }

    @Test fun scheduleArmsEveAndDayReminders() {
        val z = ZoneId.of("Asia/Muscat")
        val now = ZonedDateTime.of(2026, 5, 25, 12, 0, 0, 0, z)
        val list = Schedule.upcoming(Cities.default, now, CalcSettings(), List(6) { AlertMode.OFF }, 0,
            occasionEveMinutes = 20 * 60, occasionDayMinutes = 9 * 60)
        assertTrue(list.all { it.kind == Kind.OCCASION })
        // eve of Arafah (25th 20:00) and eve of Eid (26th 20:00) on the Isha carrier
        assertEquals(listOf(25, 26), list.filter { it.prayer == Prayer.ISHA }.map { it.at.dayOfMonth })
        assertTrue(list.filter { it.prayer == Prayer.ISHA }.all { it.at.hour == 20 })
        // morning of Arafah (26th) and Eid (27th) on the Fajr carrier
        assertEquals(listOf(26, 27), list.filter { it.prayer == Prayer.FAJR }.map { it.at.dayOfMonth })
        assertTrue(list.filter { it.prayer == Prayer.FAJR }.all { it.at.hour == 9 })
        assertEquals(list.size, list.map { it.requestCode }.toSet().size)
        assertTrue(list.all { it.requestCode in 0 until Schedule.MAX_CODES })
        // off by default: no occasion alerts unless asked
        assertTrue(Schedule.upcoming(Cities.default, now, CalcSettings(), List(6) { AlertMode.OFF }, 0)
            .none { it.kind == Kind.OCCASION })
    }
}
