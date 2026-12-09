package com.midroid.prayertimes.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.midroid.prayertimes.PrayerApp
import com.midroid.prayertimes.R
import com.midroid.prayertimes.domain.Travel
import com.midroid.prayertimes.notify.Notifier

/**
 * Travel mode: on app open / widget / alarm refresh, compare the device's last-known
 * (coarse) location with the last saved GPS place. When it moved more than
 * [Travel.THRESHOLD_KM], adopt the new location: prayer times, alarms and widgets follow
 * automatically via [SettingsRepo.onChange], plus an informational notification.
 *
 * No background tracking (only evaluated on explicit refresh entry points), no new
 * permission (coarse only; never BACKGROUND_LOCATION), no network (offline reverse
 * naming via [Locator.toPlace]).
 */
object TravelCheck {
    const val NOTIF_ID = 2300

    /** @return true when the place was updated */
    fun checkAndApply(ctx: Context): Boolean {
        val app = ctx.applicationContext as PrayerApp
        val s = app.settings.state.value
        // only meaningful with the automatic GPS location (never manual coordinates / picked city)
        if (!s.travelOn || s.manual != null || s.place.id != "gps") return false
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return false
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return false
        val now = System.currentTimeMillis()
        val loc = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .filter { Travel.isFresh(it.time, now) }
            .maxByOrNull { it.time } ?: return false // no fresh fix: ignore stale last-known locations
        if (!Travel.shouldUpdate(s.place.lat, s.place.lon, loc.latitude, loc.longitude)) return false
        val np = Locator.toPlace(loc.latitude, loc.longitude)
        app.settings.update { it.copy(place = np) } // persists GPS + re-arms alarms + refreshes widgets via onChange
        Notifier.channels(ctx)
        val ar = ctx.resources.configuration.locales[0].language == "ar"
        Notifier.post(ctx, NOTIF_ID, Notifier.base(ctx, Notifier.CH_REMIND,
            ctx.getString(R.string.travel_updated_title), if (ar) np.nameAr else np.nameEn))
        return true
    }
}
