package com.midroid.prayertimes

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.compose
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerEngine
import com.midroid.prayertimes.widget.NextPrayerWidget
import com.midroid.prayertimes.widget.WidgetModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class NextWidgetTest {
    private val ctx = ApplicationProvider.getApplicationContext<PrayerApp>()
    private val z = ZoneId.of("Asia/Muscat")
    private val now = ZonedDateTime.of(2026, 10, 16, 14, 25, 37, 0, z)
    init { PrayerApp.clock = Clock.fixed(now.toInstant(), z) }

    @Test fun smallWidgetShowsSameNextAsFullModel() {
        val s = ctx.settings.state.value
        val d = WidgetModel.build(ctx, s, now)
        val st = PrayerEngine.now(s.place, now, s.calc)
        assertEquals(Prayer.ASR, st.next)
        assertEquals(d.next, com.midroid.prayertimes.notify.Notifier.prayerLabel(ctx, st.next, true))
        assertEquals(st.remaining.toMillis(), d.remainingMs)
        assertEquals(PrayerEngine.day(s.place, now.toLocalDate(), s.calc)[Prayer.ASR], d.refreshAt)
    }

    @OptIn(ExperimentalGlanceApi::class)
    private fun renderSmall(name: String, night: Boolean) {
        val c = if (night) ctx.createConfigurationContext(android.content.res.Configuration(ctx.resources.configuration).apply {
            uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or android.content.res.Configuration.UI_MODE_NIGHT_YES }) else ctx
        val rv = runBlocking { NextPrayerWidget().compose(c, size = DpSize(130.dp, 60.dp)) }
        val parent = FrameLayout(c)
        val v = rv.apply(c, parent)
        val dens = c.resources.displayMetrics.density
        val w = (130 * dens).toInt(); val h = (60 * dens).toInt()
        parent.addView(v)
        parent.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        parent.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        parent.draw(Canvas(bmp))
        File("build/screenshots").apply { mkdirs() }.let { File(it, "$name.png").outputStream().use { o -> bmp.compress(Bitmap.CompressFormat.PNG, 100, o) } }
        assertTrue(bmp.width > 0 && bmp.height > 0)
    }

    @OptIn(ExperimentalGlanceApi::class)
    @Test fun smallWidgetComposes() {
        renderSmall("w_small_ar_light", false)
        renderSmall("w_small_ar_dark", true)
    }
}
