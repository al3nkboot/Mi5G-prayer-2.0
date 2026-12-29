package com.midroid.prayertimes

import android.app.Application
import com.midroid.prayertimes.data.SettingsRepo
import java.time.Clock

class PrayerApp : Application() {
    lateinit var settings: SettingsRepo
    lateinit var prayerLog: com.midroid.prayertimes.data.PrayerLogStore
    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepo(this)
        prayerLog = com.midroid.prayertimes.data.PrayerLogStore(this)
        com.midroid.prayertimes.notify.Notifier.channels(this)
        settings.onChange = { if (!it.autoSilent) com.midroid.prayertimes.notify.Silencer.restore(this); runCatching { com.midroid.prayertimes.notify.Alarms.reschedule(this, it) }; com.midroid.prayertimes.widget.Widgets.refresh(this) }
        runCatching { com.midroid.prayertimes.notify.Alarms.reschedule(this) }
    }
    companion object { /** swappable for deterministic tests/screenshots */ @Volatile var clock: Clock = Clock.systemDefaultZone() }
}
