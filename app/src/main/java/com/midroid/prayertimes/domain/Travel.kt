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
    private const val EARTH_KM = 6371.0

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
