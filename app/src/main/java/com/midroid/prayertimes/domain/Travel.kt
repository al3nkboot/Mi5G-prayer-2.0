package com.midroid.prayertimes.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Travel mode: when the device moved far from the last saved GPS place, adopt the new
 * location instead. Pure distance/threshold logic; the Android side ([Locator], last-known
 * location, notification) lives in data/TravelCheck.
 */
object Travel {
    /** Minimum move that counts as travelling. */
    const val THRESHOLD_KM = 50.0
    /** Last-known fixes older than this are stale and must not trigger travel mode. */
    const val MAX_FIX_AGE_MS = 30L * 60 * 1000
    /** Tolerated clock skew for a fix timestamp slightly in the future. */
    private const val FUTURE_SKEW_MS = 60L * 1000
    private const val EARTH_KM = 6371.0

    /** True when [fixTimeMs] is recent enough (and not zero) to be trusted at [nowMs]. */
    fun isFresh(fixTimeMs: Long, nowMs: Long): Boolean =
        fixTimeMs > 0 && nowMs - fixTimeMs in -FUTURE_SKEW_MS..MAX_FIX_AGE_MS

    /** Great-circle distance (haversine). */
    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /** True when the move is strictly more than [THRESHOLD_KM]. */
    fun shouldUpdate(oldLat: Double, oldLon: Double, newLat: Double, newLon: Double): Boolean =
        haversineKm(oldLat, oldLon, newLat, newLon) > THRESHOLD_KM
}
