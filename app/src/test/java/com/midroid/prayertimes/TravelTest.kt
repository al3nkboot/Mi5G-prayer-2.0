package com.midroid.prayertimes

import com.midroid.prayertimes.data.Cities
import com.midroid.prayertimes.domain.Travel
import org.junit.Assert.*
import org.junit.Test

class TravelTest {
    private val muscat = Cities.byId("muscat")!!
    private val nizwa = Cities.byId("nizwa")!!
    private val bawshar = Cities.byId("bawshar")!!

    @Test fun muscatToNizwaIsAboutAHundredKm() {
        val km = Travel.haversineKm(muscat.lat, muscat.lon, nizwa.lat, nizwa.lon)
        assertTrue("Muscat-Nizwa = $km km", km in 100.0..160.0)
        assertTrue(Travel.shouldUpdate(muscat.lat, muscat.lon, nizwa.lat, nizwa.lon))
    }

    @Test fun shortMovesDoNotTrigger() {
        // neighbouring suburb (~1 km)
        val near = Travel.haversineKm(muscat.lat, muscat.lon, bawshar.lat, bawshar.lon)
        assertTrue("Muscat-Bawshar = $near km", near < 10.0)
        assertFalse(Travel.shouldUpdate(muscat.lat, muscat.lon, bawshar.lat, bawshar.lon))
        // an explicit ~10 km move east stays below the threshold
        val lon10 = muscat.lon + 10.0 / (111.32 * Math.cos(Math.toRadians(muscat.lat)))
        assertTrue(Travel.haversineKm(muscat.lat, muscat.lon, muscat.lat, lon10) in 9.0..11.0)
        assertFalse(Travel.shouldUpdate(muscat.lat, muscat.lon, muscat.lat, lon10))
        // zero move never triggers
        assertFalse(Travel.shouldUpdate(muscat.lat, muscat.lon, muscat.lat, muscat.lon))
    }

    @Test fun freshFixesAreAccepted() {
        val now = 1_700_000_000_000L
        assertTrue(Travel.isFresh(now, now))
        assertTrue(Travel.isFresh(now - 60_000L, now)) // one minute old
        assertTrue(Travel.isFresh(now - Travel.MAX_FIX_AGE_MS, now)) // exactly at the limit
    }

    @Test fun staleFixIsRejected() {
        val now = 1_700_000_000_000L
        assertFalse(Travel.isFresh(now - 31L * 60 * 1000, now))
        assertFalse(Travel.isFresh(now - Travel.MAX_FIX_AGE_MS - 1, now))
    }

    @Test fun zeroTimeIsRejected() {
        assertFalse(Travel.isFresh(0L, 1_700_000_000_000L))
    }

    @Test fun justOverFiftyTriggers() {
        val cos = Math.cos(Math.toRadians(muscat.lat))
        val lon51 = muscat.lon + 51.0 / (111.32 * cos)
        assertTrue(Travel.haversineKm(muscat.lat, muscat.lon, muscat.lat, lon51) in 50.0..52.0)
        assertTrue(Travel.shouldUpdate(muscat.lat, muscat.lon, muscat.lat, lon51))
        assertEquals(50.0, Travel.THRESHOLD_KM, 0.0)
    }
}
