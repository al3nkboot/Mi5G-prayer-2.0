package com.midroid.prayertimes.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.color.ColorProvider
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.midroid.prayertimes.MainActivity
import com.midroid.prayertimes.PrayerApp
import com.midroid.prayertimes.R
import com.midroid.prayertimes.data.AppSettings
import com.midroid.prayertimes.data.ThemeMode
import com.midroid.prayertimes.domain.NowState
import com.midroid.prayertimes.domain.Hijri
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerEngine
import com.midroid.prayertimes.notify.Alarms
import com.midroid.prayertimes.notify.Notifier
import com.midroid.prayertimes.ui.formatTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.ZonedDateTime
import kotlin.math.roundToInt

/** Everything the widget shows, computed once per update (pure). */
data class WidgetData(
    val city: String, val hijri: String, val next: String, val nextTime: String, val remainingMs: Long,
    val rows: List<Triple<String, String, Boolean>>, // the five prayers: name, time, highlighted
    /** when the widget must be refreshed next (next prayer boundary or local midnight) */
    val refreshAt: ZonedDateTime,
    val rtl: Boolean,
)

object WidgetModel {
    private val FIVE = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

    /** Next of the five prayers today; after Isha the current one (Isha) stays highlighted. */
    fun highlighted(st: NowState): Prayer =
        FIVE.firstOrNull { st.next == it && st.nextAt.toLocalDate() == st.day.date }
            ?: if (st.next == Prayer.SUNRISE) Prayer.DHUHR else Prayer.ISHA

    /** The app's own language (AppCompat per-app locale), not just the system one. */
    fun localized(ctx: Context): Context {
        // API 33+: the platform already applies the per-app locale to our resources.
        // shortcut: below 33 AppCompat only knows the choice once an activity ran in this process; upgrade by mirroring the language into AppSettings.
        val l = AppCompatDelegate.getApplicationLocales()
        if (Build.VERSION.SDK_INT >= 33 || l.isEmpty) return ctx
        return ctx.createConfigurationContext(Configuration(ctx.resources.configuration).apply { setLocale(l[0]) })
    }

    fun build(ctx: Context, s: AppSettings, now: ZonedDateTime): WidgetData {
        val loc = ctx.resources.configuration.locales[0]
        val ar = loc.language == "ar"
        val st = PrayerEngine.now(s.place, now, s.calc)
        val friday = { d: java.time.LocalDate -> d.dayOfWeek == DayOfWeek.FRIDAY }
        val local = now.withZoneSameInstant(s.place.zoneId)
        val midnight = local.toLocalDate().plusDays(1).atStartOfDay(s.place.zoneId)
        val hl = highlighted(st)
        return WidgetData(
            city = if (ar) s.place.nameAr else s.place.nameEn,
            hijri = Hijri.format(Hijri.at(s.place, now, s.calc, s.hijriAdjust), ar),
            next = Notifier.prayerLabel(ctx, st.next, friday(st.nextAt.toLocalDate())),
            nextTime = formatTime(st.nextAt, ar),
            remainingMs = st.remaining.toMillis(),
            rows = FIVE.map { p -> Triple(Notifier.prayerLabel(ctx, p, friday(st.day.date)), formatTime(st.day[p], ar), p == hl) },
            refreshAt = if (st.nextAt.isBefore(midnight)) st.nextAt else midnight,
            rtl = TextUtils.getLayoutDirectionFromLocale(loc) == View.LAYOUT_DIRECTION_RTL,
        )
    }
}

class PrayerWidget : GlanceAppWidget() {
    /** 2x1: next prayer only; 4x2: five prayers in a row; 4x3+: vertical list. */
    companion object { val SMALL = DpSize(110.dp, 40.dp); val WIDE = DpSize(250.dp, 110.dp); val TALL = DpSize(250.dp, 200.dp) }
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, WIDE, TALL))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as PrayerApp
        val s = app.settings.state.value
        val c = WidgetModel.localized(context)
        val d = WidgetModel.build(c, s, ZonedDateTime.now(PrayerApp.clock))
        provideContent { Content(c, d, s.theme) }
    }

    @Composable
    fun Content(ctx: Context, d: WidgetData, theme: ThemeMode = ThemeMode.SYSTEM) {
        // app theme setting wins; SYSTEM follows the launcher's dark/light
        fun col(day: Long, night: Long) = when (theme) {
            ThemeMode.SYSTEM -> ColorProvider(day = Color(day), night = Color(night))
            ThemeMode.LIGHT -> ColorProvider(day = Color(day), night = Color(day))
            ThemeMode.DARK, ThemeMode.GOLD -> ColorProvider(day = Color(night), night = Color(night))
        }
        val bg = col(0xFFFFFBF2, 0xFF201910)
        val fg = col(0xFF2A2118, 0xFFF0E6D6)
        val dim = col(0xFF6B5B45, 0xFFC7B79E)
        val gold = col(0xFFB7791F, 0xFFE9B949)
        val hl = col(0xFFF3E1BF, 0xFF4A3410)
        val hlFg = col(0xFF3E2B0A, 0xFFF6E3BE)
        val size = LocalSize.current
        val wide = size.width >= WIDE.width && size.height >= WIDE.height
        val tall = wide && size.height >= TALL.height
        val cdColor = when (theme) { ThemeMode.LIGHT -> 0xFFB7791F.toInt(); ThemeMode.DARK, ThemeMode.GOLD -> 0xFFE9B949.toInt(); else -> null }
        // RemoteViews are inflated in the launcher: force the app's direction via a container view
        AndroidRemoteViews(RemoteViews(ctx.packageName, if (d.rtl) R.layout.widget_root_rtl else R.layout.widget_root_ltr), R.id.widget_root,
            GlanceModifier.fillMaxSize()) {
        Column(GlanceModifier.fillMaxSize().background(bg).cornerRadius(24.dp).padding(horizontal = 12.dp, vertical = if (wide) 8.dp else 4.dp)
            .clickable(actionStartActivity<MainActivity>()), verticalAlignment = Alignment.CenterVertically) {
            if (wide || size.height >= 80.dp) Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(GlanceModifier.defaultWeight()) { OasisText(d.city, fg, 12f, bold = true, maxLines = 1, heightEm = 1.70f) }
                OasisText(d.hijri, gold, 11f, maxLines = 1, heightEm = 1.85f)
            }
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val nameSp = if (tall) 23f else 16f
                val timeSp = if (tall) 15f else if (wide) 12f else 11f
                if (wide && !tall) Row(GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) { // one line saves height in 4x2
                    OasisText(d.next, gold, nameSp, bold = true, maxLines = 1, heightEm = 1.70f); Spacer(GlanceModifier.width(8.dp)); OasisText(d.nextTime, dim, timeSp, maxLines = 1, heightEm = 1.85f)
                } else Column(GlanceModifier.defaultWeight()) {
                    OasisText(d.next, gold, nameSp, bold = true, maxLines = 1, heightEm = 1.70f)
                    OasisText(d.nextTime, dim, timeSp, maxLines = 1, heightEm = 1.85f)
                }
                AndroidRemoteViews(countdown(ctx, d.remainingMs, if (tall) 30f else if (wide) 20f else 16f, cdColor), GlanceModifier.wrapContentWidth().wrapContentHeight())
            }
            if (tall) {
                Spacer(GlanceModifier.height(2.dp))
                d.rows.forEach { (name, time, on) ->
                    Row(GlanceModifier.fillMaxWidth().cornerRadius(12.dp).background(if (on) hl else bg).padding(horizontal = 10.dp, vertical = 1.dp)) {
                        Box(GlanceModifier.defaultWeight()) { OasisText(name, if (on) hlFg else fg, 15f, bold = on, maxLines = 1, heightEm = 1.70f) }
                        OasisText(time, if (on) hlFg else fg, 15f, bold = on, maxLines = 1, heightEm = 1.85f)
                    }
                }
            } else if (wide) {
                Spacer(GlanceModifier.height(2.dp))
                Row(GlanceModifier.fillMaxWidth()) {
                    d.rows.forEach { (name, time, on) ->
                        Column(GlanceModifier.defaultWeight().cornerRadius(12.dp).background(if (on) hl else bg).padding(vertical = 1.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            OasisText(name, if (on) hlFg else dim, 11f, bold = on, maxLines = 1, heightEm = 1.70f)
                            OasisText(time.substringBefore(' '), if (on) hlFg else fg, 13f, bold = true, maxLines = 1, heightEm = 1.45f)
                        }
                    }
                }
            }
        }
        }
    }

    /** Platform Chronometer counting down: ticks on its own, so the widget needs no polling. */
    private fun countdown(ctx: Context, remainingMs: Long, sp: Float, color: Int?) = RemoteViews(ctx.packageName, R.layout.widget_countdown).apply {
        setChronometer(R.id.countdown, SystemClock.elapsedRealtime() + remainingMs, null, true)
        setChronometerCountDown(R.id.countdown, true)
        setTextViewTextSize(R.id.countdown, TypedValue.COMPLEX_UNIT_SP, sp)
        setInt(R.id.countdown, "setHeight", (sp * ctx.resources.displayMetrics.scaledDensity * 1.50f).roundToInt())
        color?.let { setTextColor(R.id.countdown, it) }
    }
}

class PrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerWidget()
    override fun onEnabled(context: Context) { super.onEnabled(context); Widgets.scheduleBoundary(context) }
    override fun onUpdate(context: Context, m: android.appwidget.AppWidgetManager, ids: IntArray) {
        super.onUpdate(context, m, ids); Widgets.scheduleBoundary(context)
    }
    override fun onDisabled(context: Context) { super.onDisabled(context); Widgets.onReceiverDisabled(context) }
}

/** Fires at the next prayer boundary / midnight, refreshes widgets and re-arms itself. */
class WidgetTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        com.midroid.prayertimes.data.TravelCheck.checkAndApply(context) // adopts a moved GPS location (> 50 km); no-op otherwise
        Widgets.refreshAsync(this, context)
    }
}

object Widgets {
    const val REQ = 99
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun pi(ctx: Context, flags: Int) = PendingIntent.getBroadcast(ctx, REQ, Intent(ctx, WidgetTickReceiver::class.java), flags or PendingIntent.FLAG_IMMUTABLE)

    fun hasWidgets(ctx: Context): Boolean = runCatching {
        val m = android.appwidget.AppWidgetManager.getInstance(ctx)
        m.getAppWidgetIds(android.content.ComponentName(ctx, PrayerWidgetReceiver::class.java)).isNotEmpty() ||
            m.getAppWidgetIds(android.content.ComponentName(ctx, NextPrayerWidgetReceiver::class.java)).isNotEmpty()
    }.getOrDefault(false)

    /** Refreshes both the full widget and the small next-prayer widget through one boundary alarm. */
    fun refresh(ctx: Context): Job? {
        if (!hasWidgets(ctx)) return null
        val app = ctx.applicationContext
        val job = scope.launch {
            runCatching { PrayerWidget().updateAll(app) }
            runCatching { NextPrayerWidget().updateAll(app) }
        }
        scheduleBoundary(ctx)
        return job
    }

    /** From a receiver: keep the process alive until Glance has pushed the new RemoteViews (boot, alarm). */
    fun refreshAsync(r: BroadcastReceiver, ctx: Context) {
        val p: BroadcastReceiver.PendingResult? = r.goAsync() // null when onReceive is called directly (tests)
        refresh(ctx)?.invokeOnCompletion { p?.finish() } ?: p?.finish()
    }

    /** @return the planned refresh time (null when there are no widgets) */
    fun scheduleBoundary(ctx: Context, now: ZonedDateTime = ZonedDateTime.now(PrayerApp.clock)): ZonedDateTime? {
        if (!hasWidgets(ctx)) return null
        val s = (ctx.applicationContext as PrayerApp).settings.state.value
        val at = WidgetModel.build(ctx, s, now).refreshAt.plusSeconds(1)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val t = at.toInstant().toEpochMilli()
        if (Alarms.canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC, t, pi(ctx, PendingIntent.FLAG_UPDATE_CURRENT))
        else am.setAndAllowWhileIdle(AlarmManager.RTC, t, pi(ctx, PendingIntent.FLAG_UPDATE_CURRENT))
        return at
    }

    fun cancelBoundary(ctx: Context) { ctx.getSystemService(AlarmManager::class.java).cancel(pi(ctx, PendingIntent.FLAG_UPDATE_CURRENT)) }
}

/**
 * Re-arms the shared boundary alarm after a receiver is disabled, but only if another widget
 * (big or small) still exists: [Widgets.scheduleBoundary] returns null when none remain.
 */
fun Widgets.onReceiverDisabled(ctx: Context) {
    cancelBoundary(ctx)
    scheduleBoundary(ctx)
}
