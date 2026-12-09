package com.midroid.prayertimes.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
import com.midroid.prayertimes.data.ThemeMode
import com.midroid.prayertimes.notify.Alarms
import com.midroid.prayertimes.ui.formatTime
import java.time.ZonedDateTime

/**
 * Small companion widget (1x1 / 2x1): next prayer name, its time and the countdown only.
 * Data comes from the same [WidgetModel.build] as [PrayerWidget] and it is refreshed by
 * the same [Widgets] machinery (boundary alarm + [Widgets.refresh]).
 */
class NextPrayerWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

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
            ThemeMode.LIGHT -> ColorProvider(day = Color(day), night = Color(night))
            ThemeMode.DARK, ThemeMode.GOLD -> ColorProvider(day = Color(night), night = Color(night))
        }
        val bg = col(0xFFFFFCF5, 0xFF152424)
        val dim = col(0xFF5B5A52, 0xFFB4C2BF)
        val gold = col(0xFF9A6B00, 0xFFE9B949)
        val cdColor = when (theme) { ThemeMode.LIGHT -> 0xFF0F4C4A.toInt(); ThemeMode.DARK, ThemeMode.GOLD -> 0xFF7FD3C6.toInt(); else -> null }
        AndroidRemoteViews(RemoteViews(ctx.packageName, if (d.rtl) R.layout.widget_root_rtl else R.layout.widget_root_ltr), R.id.widget_root,
            GlanceModifier.fillMaxSize()) {
            Column(GlanceModifier.fillMaxSize().background(bg).cornerRadius(20.dp).padding(horizontal = 12.dp, vertical = 6.dp)
                .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(d.next, maxLines = 1, style = TextStyle(color = gold, fontWeight = FontWeight.Bold, fontSize = 19.sp))
                Text(d.nextTime, maxLines = 1, style = TextStyle(color = dim, fontSize = 13.sp))
                AndroidRemoteViews(countdown(ctx, d.remainingMs, 20f, cdColor), GlanceModifier.wrapContentWidth().wrapContentHeight())
            }
        }
    }

    /** Platform Chronometer counting down: ticks on its own, so the widget needs no polling. */
    private fun countdown(ctx: Context, remainingMs: Long, sp: Float, color: Int?) = RemoteViews(ctx.packageName, R.layout.widget_countdown).apply {
        setChronometer(R.id.countdown, SystemClock.elapsedRealtime() + remainingMs, null, true)
        setChronometerCountDown(R.id.countdown, true)
        setTextViewTextSize(R.id.countdown, TypedValue.COMPLEX_UNIT_SP, sp)
        color?.let { setTextColor(R.id.countdown, it) }
    }
}

class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextPrayerWidget()
    override fun onEnabled(context: Context) { super.onEnabled(context); Widgets.scheduleBoundary(context) }
    override fun onUpdate(context: Context, m: AppWidgetManager, ids: IntArray) {
        super.onUpdate(context, m, ids); Widgets.scheduleBoundary(context)
    }
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        // the big widget may still be present: re-arm only when something remains
        Widgets.cancelBoundary(context); Widgets.scheduleBoundary(context)
    }
}
