package com.midroid.prayertimes.widget

import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.layout.*
import androidx.glance.unit.ColorProvider
import com.midroid.prayertimes.R
import kotlin.math.roundToInt

@Composable
fun OasisText(text: String, color: ColorProvider, sp: Float, bold: Boolean = false, modifier: GlanceModifier = GlanceModifier.wrapContentWidth().wrapContentHeight(), maxLines: Int = 1, heightEm: Float = 1.70f) {
    val ctx = LocalContext.current
    val dm = ctx.resources.displayMetrics
    val rv = RemoteViews(ctx.packageName, if (bold) R.layout.widget_text_bold else R.layout.widget_text).apply {
        setTextViewText(R.id.widget_text, text)
        setTextColor(R.id.widget_text, color.getColor(ctx).toArgb())
        setTextViewTextSize(R.id.widget_text, TypedValue.COMPLEX_UNIT_SP, sp)
        setInt(R.id.widget_text, "setMaxLines", maxLines)
        setInt(R.id.widget_text, "setHeight", (sp * dm.scaledDensity * heightEm).roundToInt())
    }
    AndroidRemoteViews(rv, modifier)
}
