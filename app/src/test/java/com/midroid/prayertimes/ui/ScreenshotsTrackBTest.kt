package com.midroid.prayertimes.ui

import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.prayertimes.PrayerApp
import com.midroid.prayertimes.data.ThemeMode
import com.midroid.prayertimes.domain.Prayer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

private fun ShotsBase.back() {
    rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
}

private fun ShotsBase.atHome(): Boolean =
    rule.onAllNodesWithTag("settings").fetchSemanticsNodes().isNotEmpty()

private fun ShotsBase.backToHome() {
    rule.waitForIdle()
    var guard = 0
    while (!atHome() && guard < 4) { back(); rule.waitForIdle(); guard++ }
}

private fun ShotsBase.openTile(tag: String) {
    rule.onNodeWithTag(tag).performScrollTo().performClick()
    rule.waitForIdle()
}

/** Seed visible state: some marks today, a qada debt, and «مسجدي» on with offsets. */
private fun ShotsBase.seedTrackB() {
    val app = rule.activity.application as PrayerApp
    val today = LocalDate.of(2026, 10, 16) // fixed clock date of ShotsBase (Friday)
    rule.runOnUiThread {
        app.prayerLog.cycle(today, Prayer.FAJR)                    // on time
        app.prayerLog.cycle(today, Prayer.DHUHR)                   // on time
        app.prayerLog.cycle(today, Prayer.DHUHR)                   // -> qada
        app.prayerLog.cycle(today.minusDays(1), Prayer.FAJR)
        app.prayerLog.cycle(today.minusDays(1), Prayer.DHUHR)
        app.prayerLog.cycle(today.minusDays(1), Prayer.ASR)
        app.prayerLog.cycle(today.minusDays(1), Prayer.MAGHRIB)
        app.prayerLog.cycle(today.minusDays(1), Prayer.ISHA)
        app.prayerLog.setDebt(7)
        app.settings.update { it.copy(iqamaOn = true, iqamaOffsets = listOf(30, 0, 20, 15, 10, 25), iqamaRemindMin = 5) }
    }
    rule.waitForIdle()
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsTrackBArTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        seedTrackB()

        openTile("log")
        shot("200_log_ar_light")
        theme(ThemeMode.DARK)
        shot("201_log_ar_dark")
        theme(ThemeMode.LIGHT)
        backToHome()

        openTile("khatma")
        shot("202_khatma_ar_light")
        theme(ThemeMode.DARK)
        shot("203_khatma_ar_dark")
        theme(ThemeMode.LIGHT)
        backToHome()

        openTile("masjid")
        shot("204_masjid_ar_light")
        theme(ThemeMode.DARK)
        shot("205_masjid_ar_dark")
        theme(ThemeMode.LIGHT)
        backToHome()
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w393dp-h852dp-xhdpi")
class ScreenshotsTrackBEnTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        seedTrackB()

        openTile("log")
        shot("206_log_en_light")
        backToHome()

        openTile("khatma")
        shot("207_khatma_en_light")
        backToHome()

        openTile("masjid")
        shot("208_masjid_en_light")
        backToHome()
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsTrackBFont200Test : ShotsBase() {
    @Test fun render() {
        try {
            theme(ThemeMode.LIGHT)
            seedTrackB()
            org.robolectric.RuntimeEnvironment.setFontScale(2f)
            rule.activity.runOnUiThread { rule.activity.recreate() }
            rule.waitForIdle()

            openTile("log")
            shot("209_log_ar_font200")
            backToHome()

            openTile("khatma")
            shot("210_khatma_ar_font200")
            backToHome()

            openTile("masjid")
            shot("211_masjid_ar_font200")
            backToHome()
        } finally {
            org.robolectric.RuntimeEnvironment.setFontScale(1f)
        }
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsTrackBBottomTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        seedTrackB()

        openTile("log")
        repeat(10) { rule.onRoot().performTouchInput { swipeUp() }; rule.waitForIdle() }
        shot("212_log_ar_bottom")
        backToHome()

        openTile("masjid")
        repeat(10) { rule.onRoot().performTouchInput { swipeUp() }; rule.waitForIdle() }
        shot("213_masjid_ar_bottom")
        backToHome()
    }
}
