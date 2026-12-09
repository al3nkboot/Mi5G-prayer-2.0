package com.midroid.prayertimes.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.midroid.prayertimes.R
import com.midroid.prayertimes.domain.MonthRow
import com.midroid.prayertimes.domain.Place
import com.midroid.prayertimes.domain.Prayer
import java.io.File
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Renders the month table to a PNG bitmap with android.graphics only (offline). */
object MonthShare {
    fun render(
        rows: List<MonthRow>,
        month: YearMonth,
        place: Place,
        arabic: Boolean,
        prayerName: (Prayer) -> String,
        headerDate: String,
        headerHijri: String,
    ): Bitmap {
        val cols = 8
        val pad = 24f
        val rowH = 72f
        val headerH = 110f
        val titleH = 90f
        // measure widest cell per column
        val probe = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 30f; typeface = Typeface.DEFAULT }
        fun w(s: String) = probe.measureText(s)
        val widths = FloatArray(cols) { 140f }
        widths[0] = maxOf(170f, rows.maxOfOrNull { w(cellDate(it, arabic)) } ?: 170f) + pad * 2
        widths[1] = maxOf(150f, rows.maxOfOrNull { w(cellHijri(it, arabic)) } ?: 150f) + pad * 2
        for (i in Prayer.entries.indices) {
            val pi = Prayer.entries[i]
            val hw = w(prayerName(pi))
            val cw = rows.maxOfOrNull { w(formatTime(it.times.getValue(pi), arabic)) } ?: 0f
            widths[2 + i] = maxOf(maxOf(hw, cw), 130f) + pad * 2
        }
        val totalW = widths.sum()
        val totalH = titleH + headerH + rowH * rows.size + 20f
        val bmp = Bitmap.createBitmap(totalW.toInt().coerceAtLeast(1), totalH.toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 38f; color = Color.BLACK; typeface = Typeface.DEFAULT_BOLD }
        val loc = if (arabic) Locale("ar") else Locale.ENGLISH
        val monthName = month.month.getDisplayName(TextStyle.FULL, loc)
        val title = if (arabic) "$monthName ${month.year} — ${if (arabic) place.nameAr else place.nameEn}"
        else "${if (arabic) place.nameAr else place.nameEn} — $monthName ${month.year}"
        c.drawText(title, pad, 60f, titleP)
        val headP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 30f; color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD }
        val cellP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 30f; color = Color.BLACK }
        val todayP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 30f; color = Color.BLACK; typeface = Typeface.DEFAULT_BOLD }
        val headBg = Paint().apply { color = 0xFF00695C.toInt() }
        val todayBg = Paint().apply { color = 0xFFFFF3E0.toInt() }
        val lineP = Paint().apply { color = 0xFFBDBDBD.toInt(); strokeWidth = 1f }
        val headers = listOf(headerDate, headerHijri) + Prayer.entries.map(prayerName)
        var x = 0f
        val today = java.time.LocalDate.now()
        // header
        var cx = 0f
        c.drawRect(0f, titleH, totalW, titleH + headerH, headBg)
        for (i in headers.indices) {
            c.drawText(headers[i], cx + pad, titleH + 68f, headP)
            cx += widths[i]
        }
        // rows
        var y = titleH + headerH
        for (r in rows) {
            if (r.date == today) c.drawRect(0f, y, totalW, y + rowH, todayBg)
            val cells = listOf(cellDate(r, arabic), cellHijri(r, arabic)) +
                Prayer.entries.map { formatTime(r.times.getValue(it), arabic) }
            var xx = 0f
            val p = if (r.date == today) todayP else cellP
            for (i in cells.indices) {
                c.drawText(cells[i], xx + pad, y + 48f, p)
                xx += widths[i]
            }
            y += rowH
            c.drawLine(0f, y, totalW, y, lineP)
            x = xx
        }
        return bmp
    }

    private fun cellDate(r: MonthRow, arabic: Boolean): String {
        val s = "${r.date.dayOfMonth}/${r.date.monthValue}"
        return if (arabic) com.midroid.prayertimes.update.localizeDigits(s, true) else s
    }

    private fun cellHijri(r: MonthRow, arabic: Boolean): String {
        val s = "${r.hijri.day}/${r.hijri.month}"
        return if (arabic) com.midroid.prayertimes.update.localizeDigits(s, true) else s
    }

    /** Writes the bitmap under cache/shared and returns a shareable content URI. */
    fun writeAndUri(ctx: android.content.Context, bmp: Bitmap, name: String): android.net.Uri {
        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
        val f = File(dir, name)
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
    }

    fun shareIntent(uri: android.net.Uri): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
