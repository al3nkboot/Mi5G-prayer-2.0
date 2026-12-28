package com.midroid.prayertimes.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.prayertimes.MainActivity
import com.midroid.prayertimes.PrayerApp
import com.midroid.prayertimes.data.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime

abstract class ShotsBase {
    init {
        MainActivity.ticking = false
        MainActivity.askOnStart = false
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        org.robolectric.Shadows.shadowOf(androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>())
            .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        // Friday 16 Oct 2026, 14:25 Muscat (between Dhuhr/Jumuah and Asr)
        PrayerApp.clock = Clock.fixed(ZonedDateTime.of(2026, 10, 16, 14, 25, 37, 0, ZoneId.of("Asia/Muscat")).toInstant(), ZoneId.of("Asia/Muscat"))
    }
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val dir = File("build/screenshots").apply { mkdirs() }
    fun shot(name: String) {
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(Canvas(bmp)) }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    fun theme(t: ThemeMode) = rule.runOnUiThread { (rule.activity.application as PrayerApp).settings.update { it.copy(theme = t) } }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsArTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT); shot("01_home_ar_light")
        theme(ThemeMode.DARK); shot("02_home_ar_dark")
        theme(ThemeMode.LIGHT)
        rule.onNodeWithTag("city").performClick(); shot("03_city_picker_ar")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithTag("settings").performClick(); shot("04_settings_notifications_ar")
        rule.onNodeWithText("English").performScrollTo(); shot("18_settings_language_ar")
        rule.onNodeWithTag("choose_file").performScrollTo(); shot("15_settings_sound_ar")
        rule.onNodeWithTag("about").performScrollTo().performClick(); shot("16_about_ar")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsExactTest : ShotsBase() {
    @Test fun render() {
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(false)
        theme(ThemeMode.LIGHT)
        rule.activity.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()
        shot("06_home_inexact_note_ar")
        rule.onNodeWithText("تفعيل").performClick(); shot("07_exact_alarm_explainer_ar")
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w393dp-h852dp-xhdpi")
class ScreenshotsEnTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT); shot("05_home_en_light")
        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("about").performScrollTo().performClick(); shot("17_about_en")
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsQiblaTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        QiblaSensorOverride.heading = Heading(220.0, lowAccuracy = true)
        rule.onNodeWithTag("qibla").performClick(); shot("08_qibla_turn_lowaccuracy_ar")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        QiblaSensorOverride.heading = Heading(261.0, lowAccuracy = false)
        rule.onNodeWithTag("qibla").performClick(); shot("09_qibla_facing_ar")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        QiblaSensorOverride.heading = null; QiblaSensorOverride.forceNoSensor = true
        rule.onNodeWithTag("qibla").performClick(); shot("10_qibla_no_sensor_ar")
        QiblaSensorOverride.forceNoSensor = false
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        theme(ThemeMode.DARK)
        QiblaSensorOverride.heading = Heading(261.0, lowAccuracy = false)
        rule.onNodeWithTag("qibla").performClick(); shot("11_qibla_facing_ar_dark")
        QiblaSensorOverride.heading = null
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsAdhkarTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        rule.onNodeWithTag("adhkar").performScrollTo(); shot("22_home_adhkar_button_ar")
        rule.onNodeWithTag("adhkar").performClick()
        rule.onNodeWithTag("count_76").performClick()
        rule.onNodeWithTag("ref_toggle_75").performClick(); shot("19_adhkar_morning_ar")
        theme(ThemeMode.DARK); shot("19b_adhkar_morning_ar_dark")
        theme(ThemeMode.LIGHT)
        rule.onNodeWithTag("tab_1").performClick(); shot("20_adhkar_evening_ar")
        rule.onNodeWithTag("tab_2").performClick(); shot("20b_adhkar_after_ar")
        rule.onNodeWithTag("tab_3").performClick(); shot("20c_adhkar_waking_ar")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithTag("auto_silent").performScrollTo().performClick()
        rule.onNodeWithTag("adhkar_am").performScrollTo().performClick()
        rule.onNodeWithTag("adhkar_pm").performScrollTo().performClick()
        rule.onNodeWithTag("auto_silent").performScrollTo(); shot("21_settings_auto_silent_ar")
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w393dp-h852dp-xhdpi")
class ScreenshotsAdhkarEnTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.DARK)
        rule.onNodeWithTag("adhkar").performScrollTo().performClick()
        rule.onNodeWithTag("ref_toggle_75").performClick(); shot("19d_adhkar_morning_en_dark")
        rule.onNodeWithTag("tab_3").performClick(); shot("20d_adhkar_waking_en_dark")
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsEgyptManualTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithText("مصر – الهيئة المصرية العامة للمساحة").performScrollTo().performClick(); shot("23_method_picker_egypt_ar")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithTag("city").performClick()
        rule.onNodeWithTag("manual").performClick()
        rule.onNodeWithTag("manual_lat").performTextInput("30.0444")
        rule.onNodeWithTag("manual_lon").performTextInput("31.2357")
        rule.onNodeWithTag("manual_name").performTextInput("القاهرة – البيت")
        rule.onNodeWithTag("manual_device_zone").performClick()
        rule.onNodeWithTag("manual_zone").performTextClearance(); rule.onNodeWithTag("manual_zone").performTextInput("Africa/Cairo")
        shot("24_manual_coords_ar")
        rule.onNodeWithTag("manual_lat").performTextClearance(); rule.onNodeWithTag("manual_lat").performTextInput("95")
        rule.onNodeWithTag("manual_save").performScrollTo().performClick(); rule.onNodeWithTag("manual_lat").performScrollTo(); shot("25_manual_coords_error_ar")
        rule.onNodeWithTag("manual_lat").performTextClearance(); rule.onNodeWithTag("manual_lat").performTextInput("30.0444")
        rule.onNodeWithTag("manual_save").performScrollTo().performClick(); shot("26_home_manual_cairo_ar")
        (rule.activity.application as com.midroid.prayertimes.PrayerApp).settings.setManual(null, true)
    }
}

@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsGoldTest : ShotsBase() {
    @Test fun render() {
        // السمة الذهبية القديمة ذابت في الوضع الداكن: القيمة المخزنة GOLD تعرض الداكن نفسه
        theme(ThemeMode.GOLD); shot("30_home_ar_gold_value_acts_dark")
        rule.onNodeWithTag("settings").performClick()
        rule.onNodeWithText("ذهبي داكن").assertDoesNotExist()
        rule.onNodeWithText("داكن").assertExists(); shot("32_settings_theme_ar_oasis")
    }
}

/** «الواحة الذهبية» — الشاشة الرئيسية: عربي فاتح/داكن مع آخر التمرير (شبكة الأدوات والتذييل). */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsOasisArTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT); shot("40_home_oasis_ar_light")
        rule.onNodeWithTag("occasions").performScrollTo(); shot("41_home_oasis_ar_light_bottom")
        rule.onNodeWithTag("city").performScrollTo()
        theme(ThemeMode.DARK); shot("42_home_oasis_ar_dark")
        rule.onNodeWithTag("occasions").performScrollTo(); shot("43_home_oasis_ar_dark_bottom")
    }
}

/** «الواحة الذهبية» — الشاشة الرئيسية: إنجليزي فاتح/داكن. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w393dp-h852dp-xhdpi")
class ScreenshotsOasisEnTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT); shot("44_home_oasis_en_light")
        rule.onNodeWithTag("occasions").performScrollTo(); shot("45_home_oasis_en_light_bottom")
        rule.onNodeWithTag("city").performScrollTo()
        theme(ThemeMode.DARK); shot("46_home_oasis_en_dark")
        rule.onNodeWithTag("occasions").performScrollTo(); shot("47_home_oasis_en_dark_bottom")
    }
}

/** «الواحة الذهبية» — خط 200% عربي: لا نص مقصوص ولا تداخل في أعلى الصفحة وآخرها. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsOasisFont200Test : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        rule.activity.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle(); shot("48_home_oasis_ar_font200")
        rule.onNodeWithTag("occasions").performScrollTo(); shot("49_home_oasis_ar_font200_bottom")
    }
}

/** «الواحة الذهبية» — إنجليزي خط 200%: لا نص مقصوص ولا تداخل. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w393dp-h852dp-xhdpi")
class ScreenshotsOasisFont200EnTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        rule.activity.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle(); shot("52_home_oasis_en_font200")
        rule.onNodeWithTag("occasions").performScrollTo(); shot("53_home_oasis_en_font200_bottom")
    }
}

/** «الواحة الذهبية» — كثافة عالية (xxhdpi): تحقق أن التخطيط لا يعتمد على مقاسات بكسل ثابتة. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xxhdpi")
class ScreenshotsOasisHighDpiTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT); shot("50_home_oasis_ar_xxhdpi")
        rule.onNodeWithTag("occasions").performScrollTo(); shot("51_home_oasis_ar_xxhdpi_bottom")
    }
}

/** «الواحة الذهبية» — شاشة القبلة بالعربية: الأوضاع الأربعة فاتح/داكن وبدون حساس. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsOasisQiblaArTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        QiblaSensorOverride.heading = Heading(220.0, lowAccuracy = true)
        rule.onNodeWithTag("qibla").performClick(); shot("60_qibla_oasis_ar_light_compass_lowacc")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        QiblaSensorOverride.heading = Heading(261.0, lowAccuracy = false)
        rule.onNodeWithTag("qibla").performClick(); shot("61_qibla_oasis_ar_light_compass_facing")
        rule.onNodeWithTag("qibla_ar_tab").performClick(); shot("62_qibla_oasis_ar_light_ar")
        rule.onNodeWithTag("qibla_shadow").performClick(); shot("63_qibla_oasis_ar_light_shadow")
        rule.onNodeWithTag("qibla_sun").performClick(); shot("64_qibla_oasis_ar_light_sun")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        theme(ThemeMode.DARK)
        QiblaSensorOverride.heading = Heading(261.0, lowAccuracy = false)
        rule.onNodeWithTag("qibla").performClick(); shot("65_qibla_oasis_ar_dark_compass")
        rule.onNodeWithTag("qibla_ar_tab").performClick(); shot("66_qibla_oasis_ar_dark_ar")
        rule.onNodeWithTag("qibla_shadow").performClick(); shot("67_qibla_oasis_ar_dark_shadow")
        rule.onNodeWithTag("qibla_sun").performClick(); shot("68_qibla_oasis_ar_dark_sun")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        QiblaSensorOverride.heading = null; QiblaSensorOverride.forceNoSensor = true
        rule.onNodeWithTag("qibla").performClick(); shot("69_qibla_oasis_ar_dark_nosensor")
        QiblaSensorOverride.forceNoSensor = false; QiblaSensorOverride.heading = null
    }
}

/** «الواحة الذهبية» — شاشة القبلة بالإنجليزية: الأوضاع الأربعة فاتح/داكن. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w393dp-h852dp-xhdpi")
class ScreenshotsOasisQiblaEnTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        QiblaSensorOverride.heading = Heading(261.0, lowAccuracy = false)
        rule.onNodeWithTag("qibla").performClick(); shot("70_qibla_oasis_en_light_compass")
        rule.onNodeWithTag("qibla_ar_tab").performClick(); shot("71_qibla_oasis_en_light_ar")
        rule.onNodeWithTag("qibla_shadow").performClick(); shot("72_qibla_oasis_en_light_shadow")
        rule.onNodeWithTag("qibla_sun").performClick(); shot("73_qibla_oasis_en_light_sun")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        theme(ThemeMode.DARK)
        QiblaSensorOverride.heading = Heading(261.0, lowAccuracy = false)
        rule.onNodeWithTag("qibla").performClick(); shot("74_qibla_oasis_en_dark_compass")
        rule.onNodeWithTag("qibla_ar_tab").performClick(); shot("75_qibla_oasis_en_dark_ar")
        rule.onNodeWithTag("qibla_shadow").performClick(); shot("76_qibla_oasis_en_dark_shadow")
        rule.onNodeWithTag("qibla_sun").performClick(); shot("77_qibla_oasis_en_dark_sun")
        QiblaSensorOverride.heading = null
    }
}

/** «الواحة الذهبية» — شاشة القبلة خط 200% عربي: لا نص مقصوص. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xhdpi")
class ScreenshotsOasisQiblaFont200Test : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        rule.activity.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()
        QiblaSensorOverride.heading = Heading(261.0, lowAccuracy = false)
        rule.onNodeWithTag("qibla").performClick(); shot("78_qibla_oasis_ar_font200_compass")
        rule.onNodeWithTag("qibla_ar_tab").performClick(); shot("79_qibla_oasis_ar_font200_ar")
        rule.onNodeWithTag("qibla_shadow").performClick(); shot("80_qibla_oasis_ar_font200_shadow")
        rule.onNodeWithTag("qibla_sun").performClick(); shot("81_qibla_oasis_ar_font200_sun")
        QiblaSensorOverride.heading = null
    }
}

/** «الواحة الذهبية» — شاشة القبلة كثافة عالية (xxhdpi). */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w393dp-h852dp-xxhdpi")
class ScreenshotsOasisQiblaHighDpiTest : ShotsBase() {
    @Test fun render() {
        theme(ThemeMode.LIGHT)
        QiblaSensorOverride.heading = Heading(261.0, lowAccuracy = false)
        rule.onNodeWithTag("qibla").performClick(); shot("82_qibla_oasis_ar_xxhdpi_compass")
        rule.onNodeWithTag("qibla_sun").performClick(); shot("83_qibla_oasis_ar_xxhdpi_sun")
        QiblaSensorOverride.heading = null
    }
}
