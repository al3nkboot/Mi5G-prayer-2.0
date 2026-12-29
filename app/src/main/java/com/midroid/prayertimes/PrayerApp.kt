package com.midroid.prayertimes

import android.app.Application
import com.midroid.prayertimes.data.SettingsRepo
import java.time.Clock

class PrayerApp : Application() {
    lateinit var settings: SettingsRepo
    lateinit var prayerLog: com.midroid.prayertimes.data.PrayerLogStore
    lateinit var khatma: com.midroid.prayertimes.data.KhatmaStore
    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepo(this)
        prayerLog = com.midroid.prayertimes.data.PrayerLogStore(this)
        khatma = com.midroid.prayertimes.data.KhatmaStore(this)
        com.midroid.prayertimes.notify.Notifier.channels(this)
        settings.onChange = { if (!it.autoSilent) com.midroid.prayertimes.notify.Silencer.restore(this); runCatching { com.midroid.prayertimes.notify.Alarms.reschedule(this, it) }; com.midroid.prayertimes.widget.Widgets.refresh(this) }
        runCatching { com.midroid.prayertimes.notify.Alarms.reschedule(this) }
    }
    companion object { /** swappable for deterministic tests/screenshots */ @Volatile var clock: Clock = Clock.systemDefaultZone() }
}
