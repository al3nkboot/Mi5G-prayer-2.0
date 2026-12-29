package com.midroid.prayertimes.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.midroid.prayertimes.PrayerApp
import com.midroid.prayertimes.R
import com.midroid.prayertimes.domain.AlertMode
import com.midroid.prayertimes.domain.Fasting
import com.midroid.prayertimes.domain.Fasting.FastKind
import com.midroid.prayertimes.domain.Kind
import com.midroid.prayertimes.domain.Prayer
import java.time.DayOfWeek
import java.time.Instant

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Silencer.ACTION_RESTORE) { Silencer.restore(ctx); return }
        val app = ctx.applicationContext as PrayerApp
        val s = app.settings.state.value
        val p = intent.getStringExtra(Alarms.EXTRA_PRAYER)?.let { n -> Prayer.entries.firstOrNull { it.name == n } }
        val at = intent.getLongExtra(Alarms.EXTRA_AT, 0L)
        val stale = at > 0 && System.currentTimeMillis() - at > 30 * 60_000L // fired very late (e.g. after long doze): skip
        if (p != null && !stale) {
            Notifier.channels(ctx)
            val friday = Instant.ofEpochMilli(at).atZone(s.place.zoneId).dayOfWeek == DayOfWeek.FRIDAY
            val name = Notifier.prayerLabel(ctx, p, friday)
            val mode = s.alerts[p.ordinal]
            val kind = intent.getStringExtra(Alarms.EXTRA_KIND)?.let { k -> Kind.entries.firstOrNull { it.name == k } } ?: Kind.PRAYER
            if (kind == Kind.REMINDER) {
                Notifier.post(ctx, 2000 + p.ordinal, Notifier.base(ctx, Notifier.CH_REMIND, ctx.getString(R.string.reminder_title, name, s.reminderMinutes), ctx.getString(R.string.app_name)))
            } else if (kind == Kind.SILENCE) {
                if (s.autoSilent) Silencer.start(ctx, s.silentMinutes, s.silentVibrate)
            } else if (kind == Kind.IMSAK) {
                Notifier.post(ctx, 2200, Notifier.base(ctx, Notifier.CH_REMIND,
                    ctx.getString(R.string.imsak_reminder_title, s.imsakReminderMin), ctx.getString(R.string.imsak_reminder_body)))
            } else if (kind == Kind.ADHKAR) {
                val tab = Notifier.adhkarTab(p)
                val title = if (tab == 4) ctx.getString(R.string.adhkar_sleep_notif)
                    else ctx.getString(if (tab == 0) R.string.adhkar_am_notif else R.string.adhkar_pm_notif)
                val body = if (tab == 4) ctx.getString(R.string.adhkar_sleep_body) else ctx.getString(R.string.app_name)
                Notifier.post(ctx, 2100 + tab, Notifier.base(ctx, Notifier.CH_REMIND, title, body)
                    .setContentIntent(Notifier.contentIntent(ctx, tab)))
            } else if (kind == Kind.FASTING) {
                // the reminder fires the evening before: the fast day is tomorrow
                val fastDate = Instant.ofEpochMilli(at).atZone(s.place.zoneId).toLocalDate().plusDays(1)
                val body = when {
                    Fasting.forDate(fastDate, s.hijriAdjust) == FastKind.WHITE_DAYS -> ctx.getString(R.string.fasting_white_body)
                    fastDate.dayOfWeek == DayOfWeek.MONDAY -> ctx.getString(R.string.fasting_mon_body)
                    else -> ctx.getString(R.string.fasting_thu_body)
                }
                Notifier.post(ctx, 2400, Notifier.base(ctx, Notifier.CH_REMIND, ctx.getString(R.string.fasting_notif_title), body))
            } else if (kind == Kind.OCCASION) {
                // evening-before reminder is armed on the Isha carrier, on-the-day on Fajr
                val fireDate = Instant.ofEpochMilli(at).atZone(s.place.zoneId).toLocalDate()
                val eve = p == Prayer.ISHA
                val list = com.midroid.prayertimes.domain.Occasions.startingOn(
                    if (eve) fireDate.plusDays(1) else fireDate, s.hijriAdjust)
                if (list.isNotEmpty()) {
                    val names = list.joinToString("، ") { ctx.getString(com.midroid.prayertimes.ui.occasionNameRes(it.id)) }
                    val titleRes = when {
                        !eve -> R.string.occasion_notif_day_title
                        com.midroid.prayertimes.domain.Occasions.isTonight(
                            com.midroid.prayertimes.domain.Hijri.at(
                                s.place,
                                java.time.ZonedDateTime.now(com.midroid.prayertimes.PrayerApp.clock),
                                s.calc,
                                s.hijriAdjust,
                            ),
                            list.first(),
                        ) -> R.string.occasion_notif_tonight_title
                        else -> R.string.occasion_notif_eve_title
                    }
                    val title = ctx.getString(titleRes, names)
                    val body = list.joinToString("، ") { ctx.getString(com.midroid.prayertimes.ui.occasionNoteRes(it.id)) }
                    Notifier.post(ctx, 2600, Notifier.base(ctx, Notifier.CH_REMIND, title, body)
                        .setContentIntent(Notifier.occasionsIntent(ctx)))
                }
            } else if (kind == Kind.IQAMA) {
                // «مسجدي»: fires at iqama time, or iqamaRemindMin minutes before it when a reminder is set
                if (s.iqamaRemindMin > 0) Notifier.post(ctx, 2700 + p.ordinal, Notifier.base(ctx, Notifier.CH_REMIND,
                    ctx.getString(R.string.iqama_soon_title, name, s.iqamaRemindMin), ctx.getString(R.string.iqama_soon_body)))
                else Notifier.post(ctx, 2700 + p.ordinal, Notifier.base(ctx, Notifier.CH_REMIND,
                    ctx.getString(R.string.iqama_now_title, name), ctx.getString(R.string.iqama_now_body)))
            } else if (kind == Kind.UNMUTE) {
                // tied to auto-silent: the phone silenced at the adhan; remind the user to restore the ringer
                Notifier.post(ctx, 2800 + p.ordinal, Notifier.base(ctx, Notifier.CH_REMIND,
                    ctx.getString(R.string.unmute_title, name), ctx.getString(R.string.unmute_body)))
            } else if (kind == Kind.FRIDAY) {
                Notifier.post(ctx, 2500, Notifier.base(ctx, Notifier.CH_REMIND, ctx.getString(R.string.friday_notif_title), ctx.getString(R.string.friday_notif_body)))
            } else when (mode) {
                AlertMode.OFF -> Unit
                AlertMode.ADHAN -> if (Notifier.audioAllowed(ctx) && Notifier.canPost(ctx)) {
                    val ok = runCatching {
                        ContextCompat.startForegroundService(ctx, Intent(ctx, AdhanService::class.java).putExtra(AdhanService.EXTRA_TITLE, ctx.getString(R.string.time_for, name)).putExtra(AdhanService.EXTRA_SOUND, s.sounds[p.ordinal].name))
                    }.onFailure { Log.w("Mi5GPrayer", "adhan service not allowed, falling back to silent", it) }.isSuccess
                    if (!ok) silent(ctx, p, name)
                } else silent(ctx, p, name)
                AlertMode.SILENT -> silent(ctx, p, name)
            }
        }
        com.midroid.prayertimes.data.TravelCheck.checkAndApply(ctx) // adopts a moved GPS location (> 50 km); no-op otherwise
        Alarms.reschedule(ctx)
        com.midroid.prayertimes.widget.Widgets.refresh(ctx)
    }

    private fun silent(ctx: Context, p: Prayer, name: String) =
        Notifier.post(ctx, 1100 + p.ordinal, Notifier.base(ctx, Notifier.CH_SILENT, ctx.getString(R.string.time_for, name), ctx.getString(R.string.app_name)))
}

/** BOOT_COMPLETED, TIME_SET, TIMEZONE_CHANGED, LOCALE_CHANGED, MY_PACKAGE_REPLACED, exact-alarm permission changes. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) { (ctx.applicationContext as com.midroid.prayertimes.PrayerApp).settings.syncGpsZone(); Alarms.reschedule(ctx); com.midroid.prayertimes.widget.Widgets.refreshAsync(this, ctx) }
}
