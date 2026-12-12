package com.midroid.prayertimes

import com.midroid.prayertimes.domain.Manufacturer
import com.midroid.prayertimes.domain.NotifLog
import com.midroid.prayertimes.domain.NotifLogEntry
import com.midroid.prayertimes.domain.ReliabilityChecks
import com.midroid.prayertimes.domain.manufacturerOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReliabilityTest {
    @Test fun manufacturerMapping() {
        assertEquals(Manufacturer.XIAOMI, manufacturerOf("Xiaomi"))
        assertEquals(Manufacturer.XIAOMI, manufacturerOf("Redmi"))
        assertEquals(Manufacturer.XIAOMI, manufacturerOf("POCO"))
        assertEquals(Manufacturer.HUAWEI, manufacturerOf("HUAWEI"))
        assertEquals(Manufacturer.HUAWEI, manufacturerOf("HONOR"))
        assertEquals(Manufacturer.SAMSUNG, manufacturerOf("samsung"))
        assertEquals(Manufacturer.OPPO, manufacturerOf("OPPO"))
        assertEquals(Manufacturer.OPPO, manufacturerOf("realme"))
        assertEquals(Manufacturer.OPPO, manufacturerOf("OnePlus"))
        assertEquals(Manufacturer.VIVO, manufacturerOf("vivo"))
        assertEquals(Manufacturer.VIVO, manufacturerOf("iQOO"))
        assertEquals(Manufacturer.OTHER, manufacturerOf("Google"))
        assertEquals(Manufacturer.OTHER, manufacturerOf(""))
        assertEquals(Manufacturer.OTHER, manufacturerOf(null))
    }

    @Test fun summaryCountsOnlyNeededActions() {
        val ok = ReliabilityChecks(true, true, true, dndNeeded = false, dndGranted = false)
        assertTrue(ok.allOk); assertEquals(0, ok.actionCount)
        val dndMissing = ok.copy(dndNeeded = true)
        assertFalse(dndMissing.allOk); assertEquals(1, dndMissing.actionCount)
        val allBad = ReliabilityChecks(false, false, false, dndNeeded = true, dndGranted = false)
        assertEquals(4, allBad.actionCount)
        val dndGranted = allBad.copy(exactAlarm = true, notifications = true, batteryExempt = true, dndGranted = true)
        assertTrue(dndGranted.allOk)
    }

    @Test fun logTrimsToNewestTwenty() {
        var entries = emptyList<NotifLogEntry>()
        for (i in 1..25) entries = NotifLog.append(entries, NotifLogEntry(i.toLong(), "n$i"))
        assertEquals(NotifLog.MAX, entries.size)
        assertEquals("n6", entries.first().title)
        assertEquals("n25", entries.last().title)
    }

    @Test fun logEncodeDecodeRoundTrip() {
        val entries = listOf(NotifLogEntry(1000, "الفجر"), NotifLogEntry(2000, "Maghrib: 18:30"))
        assertEquals(entries, NotifLog.decode(NotifLog.encode(entries)))
        assertEquals(emptyList<NotifLogEntry>(), NotifLog.decode(null))
        assertEquals(emptyList<NotifLogEntry>(), NotifLog.decode(""))
    }

    @Test fun logDecodeSkipsMalformedAndSanitizes() {
        val raw = "garbage\n\tno-time\n123\ttitle\nxyz\tbad"
        assertEquals(listOf(NotifLogEntry(123, "title")), NotifLog.decode(raw))
        val appended = NotifLog.append(emptyList(), NotifLogEntry(1, "a\tb\nc"))
        assertEquals("a b c", appended.single().title)
        assertEquals(appended, NotifLog.decode(NotifLog.encode(appended)))
    }
}
