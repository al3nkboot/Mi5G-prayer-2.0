package com.midroid.prayertimes.ui

import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.prayertimes.data.ThemeMode
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

private fun ShotsBase.back() {
    rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
}

private fun ShotsBase.atHome(): Boolean =
    rule.onAllNodesWithTag("settings").fetchSemanticsNodes().isNotEmpty()

private fun ShotsBase.backToHome() {
    rule.waitForIdle()
    var guard = 0
    while (!atHome() && guard < 4) {
        back()
        rule.waitForIdle()
        guard++
    }
}

private fun ShotsBase.shootLightDark(light: String, dark: String) {
    theme(ThemeMode.LIGHT)
    shot(light)
    theme(ThemeMode.DARK)
    shot(dark)
    theme(ThemeMode.LIGHT)
    backToHome()
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsOasisS3ArTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)

        rule.onNodeWithTag("settings").performClick()
        shootLightDark("84_settings_oasis_ar_light", "85_settings_oasis_ar_dark")

        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("about").performScrollTo().performClick()
        shootLightDark("86_about_oasis_ar_light", "87_about_oasis_ar_dark")

        rule.onNodeWithTag("adhkar").performScrollTo().performClick()
        shootLightDark("88_adhkar_oasis_ar_light", "89_adhkar_oasis_ar_dark")

        rule.onNodeWithTag("tasbih").performScrollTo().performClick()
        shootLightDark("90_tasbih_oasis_ar_light", "91_tasbih_oasis_ar_dark")

        rule.onNodeWithTag("zakat").performScrollTo().performClick()
        shootLightDark("92_zakat_oasis_ar_light", "93_zakat_oasis_ar_dark")

        rule.onNodeWithTag("city").performScrollTo().performClick()
        shootLightDark("94_city_oasis_ar_light", "95_city_oasis_ar_dark")

        rule.onNodeWithTag("city").performScrollTo().performClick()
        rule.onNodeWithTag("manual").performClick()
        shootLightDark("96_manual_oasis_ar_light", "97_manual_oasis_ar_dark")

        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        theme(ThemeMode.LIGHT)
        rule.activity.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()
        rule.onNodeWithTag("settings").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("تفعيل").performClick()
        rule.waitForIdle()
        shot("98_exact_oasis_ar_light")
        theme(ThemeMode.DARK)
        shot("99_exact_oasis_ar_dark")
        theme(ThemeMode.LIGHT)
        backToHome()
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        rule.activity.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()

        rule.onNodeWithTag("monthly").performScrollTo().performClick()
        shootLightDark("100_monthly_oasis_ar_light", "101_monthly_oasis_ar_dark")

        rule.onNodeWithTag("occasions").performScrollTo().performClick()
        shootLightDark("102_occasions_oasis_ar_light", "103_occasions_oasis_ar_dark")

        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("reliability").performClick()
        shootLightDark("104_reliability_oasis_ar_light", "105_reliability_oasis_ar_dark")
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w393dp-h852dp-xhdpi")
class ScreenshotsOasisS3EnTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)

        rule.onNodeWithTag("settings").performClick()
        shootLightDark("106_settings_oasis_en_light", "107_settings_oasis_en_dark")

        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("about").performScrollTo().performClick()
        shootLightDark("108_about_oasis_en_light", "109_about_oasis_en_dark")

        rule.onNodeWithTag("adhkar").performScrollTo().performClick()
        shootLightDark("110_adhkar_oasis_en_light", "111_adhkar_oasis_en_dark")

        rule.onNodeWithTag("tasbih").performScrollTo().performClick()
        shootLightDark("112_tasbih_oasis_en_light", "113_tasbih_oasis_en_dark")

        rule.onNodeWithTag("zakat").performScrollTo().performClick()
        shootLightDark("114_zakat_oasis_en_light", "115_zakat_oasis_en_dark")

        rule.onNodeWithTag("city").performScrollTo().performClick()
        shootLightDark("116_city_oasis_en_light", "117_city_oasis_en_dark")

        rule.onNodeWithTag("city").performScrollTo().performClick()
        rule.onNodeWithTag("manual").performClick()
        shootLightDark("118_manual_oasis_en_light", "119_manual_oasis_en_dark")

        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        theme(ThemeMode.LIGHT)
        rule.activity.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()
        rule.onNodeWithTag("settings").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Fix").performClick()
        rule.waitForIdle()
        shot("120_exact_oasis_en_light")
        theme(ThemeMode.DARK)
        shot("121_exact_oasis_en_dark")
        theme(ThemeMode.LIGHT)
        backToHome()
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        rule.activity.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()

        rule.onNodeWithTag("monthly").performScrollTo().performClick()
        shootLightDark("122_monthly_oasis_en_light", "123_monthly_oasis_en_dark")

        rule.onNodeWithTag("occasions").performScrollTo().performClick()
        shootLightDark("124_occasions_oasis_en_light", "125_occasions_oasis_en_dark")

        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("reliability").performClick()
        shootLightDark("126_reliability_oasis_en_light", "127_reliability_oasis_en_dark")
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsOasisS3Font200Test : ShotsBase() {
    @Test fun render() {
        try {
            theme(ThemeMode.LIGHT)
            org.robolectric.RuntimeEnvironment.setFontScale(2f)
            rule.activity.runOnUiThread { rule.activity.recreate() }
            rule.waitForIdle()

            rule.onNodeWithTag("settings").performClick()
            shot("128_settings_oasis_ar_font200")
            backToHome()

            rule.onNodeWithTag("settings").performClick()
            rule.onNodeWithTag("about").performScrollTo().performClick()
            shot("129_about_oasis_ar_font200")
            backToHome()

            rule.onNodeWithTag("adhkar").performScrollTo().performClick()
            shot("130_adhkar_oasis_ar_font200")
            backToHome()

            rule.onNodeWithTag("tasbih").performScrollTo().performClick()
            shot("131_tasbih_oasis_ar_font200")
            backToHome()

            rule.onNodeWithTag("zakat").performScrollTo().performClick()
            shot("132_zakat_oasis_ar_font200")
            backToHome()

            rule.onNodeWithTag("city").performScrollTo().performClick()
            shot("133_city_oasis_ar_font200")
            backToHome()

            rule.onNodeWithTag("city").performScrollTo().performClick()
            rule.onNodeWithTag("manual").performClick()
            shot("134_manual_oasis_ar_font200")
            backToHome()

            ShadowAlarmManager.setCanScheduleExactAlarms(false)
            theme(ThemeMode.LIGHT)
            rule.activity.runOnUiThread { rule.activity.recreate() }
            rule.waitForIdle()
            rule.onNodeWithTag("settings").performClick()
            rule.waitForIdle()
            rule.onNodeWithText("تفعيل").performClick()
            rule.waitForIdle()
            shot("135_exact_oasis_ar_font200")
            backToHome()
            ShadowAlarmManager.setCanScheduleExactAlarms(true)
            rule.activity.runOnUiThread { rule.activity.recreate() }
            rule.waitForIdle()

            rule.onNodeWithTag("monthly").performScrollTo().performClick()
            shot("136_monthly_oasis_ar_font200")
            backToHome()

            rule.onNodeWithTag("occasions").performScrollTo().performClick()
            shot("137_occasions_oasis_ar_font200")
            backToHome()

            rule.onNodeWithTag("settings").performClick()
            rule.onNodeWithTag("reliability").performClick()
            shot("138_reliability_oasis_ar_font200")
            backToHome()
        } finally {
            org.robolectric.RuntimeEnvironment.setFontScale(1f)
        }
    }
}

private fun ShotsBase.scrollToBottom(times: Int = 12) {
    repeat(times) {
        rule.onRoot().performTouchInput { swipeUp() }
        rule.waitForIdle()
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsOasisS3BottomTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)

        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("about").performScrollTo()
        shot("139_settings_oasis_ar_bottom")
        backToHome()

        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("about").performScrollTo().performClick()
        rule.onNodeWithText("GeoNames — CC BY 4.0 — geonames.org").performScrollTo()
        shot("140_about_oasis_ar_bottom")
        backToHome()

        rule.onNodeWithTag("adhkar").performScrollTo().performClick()
        rule.onNodeWithTag("adhkar_list").performScrollToIndex(23)
        shot("141_adhkar_oasis_ar_bottom")
        backToHome()

        rule.onNodeWithTag("monthly").performScrollTo().performClick()
        scrollToBottom()
        shot("142_monthly_oasis_ar_bottom")
        backToHome()

        rule.onNodeWithTag("occasions").performScrollTo().performClick()
        rule.onNodeWithText("أربعة عشر", substring = true).performScrollTo()
        shot("143_occasions_oasis_ar_bottom")
        backToHome()

        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("reliability").performClick()
        rule.onNodeWithText("أي تنبيه بعد", substring = true).performScrollTo()
        shot("144_reliability_oasis_ar_bottom")
        backToHome()
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xxhdpi")
class ScreenshotsOasisS3HighDpiTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)

        rule.onNodeWithTag("settings").performClick()
        shot("145_settings_oasis_ar_xxhdpi")
        backToHome()

        rule.onNodeWithTag("adhkar").performScrollTo().performClick()
        shot("146_adhkar_oasis_ar_xxhdpi")
        backToHome()

        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("reliability").performClick()
        shot("147_reliability_oasis_ar_xxhdpi")
        backToHome()

        rule.onNodeWithTag("monthly").performScrollTo().performClick()
        shot("148_monthly_oasis_ar_xxhdpi")
        backToHome()
    }
}
