package com.midroid.prayertimes

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.prayertimes.data.Cities
import com.midroid.prayertimes.domain.CalcSettings
import com.midroid.prayertimes.domain.MonthSchedule
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.ui.MonthShare
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class MonthShareRobolectricTest {
    @Test fun renderProducesBitmap() {
        val rows = MonthSchedule.rows(Cities.default, YearMonth.of(2026, 10), CalcSettings(), 0)
        val names = mapOf(
            Prayer.FAJR to "Fajr", Prayer.SUNRISE to "Sunrise", Prayer.DHUHR to "Dhuhr",
            Prayer.ASR to "Asr", Prayer.MAGHRIB to "Maghrib", Prayer.ISHA to "Isha",
        )
        val bmp = MonthShare.render(rows, YearMonth.of(2026, 10), Cities.default, false, { names.getValue(it) }, "Date", "Hijri")
        assertTrue(bmp.width > 100)
        assertEquals(rows.size, 31)
        assertTrue(bmp.height > rows.size * 50)
        val bmpAr = MonthShare.render(rows, YearMonth.of(2026, 10), Cities.default, true, { names.getValue(it) }, "التاريخ", "هجري")
        assertTrue(bmpAr.width > 100 && bmpAr.height == bmp.height)
    }
}
