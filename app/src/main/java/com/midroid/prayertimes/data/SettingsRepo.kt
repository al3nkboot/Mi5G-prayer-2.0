package com.midroid.prayertimes.data

import android.content.Context
import com.midroid.prayertimes.domain.AlertMode
import com.midroid.prayertimes.domain.Asr
import com.midroid.prayertimes.domain.CalcSettings
import com.midroid.prayertimes.domain.HighLat
import com.midroid.prayertimes.domain.Method
import com.midroid.prayertimes.domain.Place
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** GOLD قديم: ذاب في الوضع الداكن ويُحفظ الاسم لقراءة القيم المخزنة فقط. */
enum class ThemeMode { SYSTEM, LIGHT, DARK, GOLD }

/** Sound for an audible alert: bundled chime, bundled adhan recording, or the user's own file (SAF uri). */
enum class SoundChoice { CHIME, ADHAN, CUSTOM }

data class AppSettings(
    val calc: CalcSettings = CalcSettings(),
    val place: Place = Cities.default,
    /** Manual coordinates; when set they override [place] (GPS or city) until cleared. */
    val manual: Place? = null,
    /** manual place follows the device time zone */
    val manualDeviceZone: Boolean = true,
    val hijriAdjust: Int = 0,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** index = Prayer.ordinal; sunrise off by default */
    val alerts: List<AlertMode> = DEFAULT_ALERTS,
    val reminderMinutes: Int = 0,
    val sounds: List<SoundChoice> = List(6) { SoundChoice.ADHAN },
    val customUri: String? = null,
    val customName: String? = null,
    val autoSilent: Boolean = false,
    val silentMinutes: Int = 20,
    /** true = vibrate, false = silent */
    val silentVibrate: Boolean = true,
    val adhkarAm: Boolean = false,
    /** minutes after Fajr */
    val adhkarAmOffset: Int = 30,
    val adhkarPm: Boolean = false,
    /** minutes after Asr */
    val adhkarPmOffset: Int = 30,
    /** Ramadan mode master switch (card auto-shows only during Ramadan) */
    val ramadanOn: Boolean = true,
    /** imsak = Fajr minus this many minutes */
    val imsakOffsetMin: Int = 10,
    /** minutes before imsak for the reminder, 0 = off */
    val imsakReminderMin: Int = 0,
    /** voluntary-fast reminders: white days (13-15 Hijri) and Monday/Thursday */
    val fastWhite: Boolean = false,
    val fastWeekly: Boolean = false,
    /** evening-before reminder = Isha plus this many minutes (default 30) */
    val fastAfterIshaMin: Int = 30,
    /** Friday daytime reminder */
    val fridayOn: Boolean = false,
    /** Friday reminder as minutes since midnight (default 09:00) */
    val fridayMinutes: Int = 9 * 60,
    /** nightly sleep-adhkar reminder */
    val sleepReminderOn: Boolean = false,
    /** sleep reminder as minutes since midnight (default 22:00) */
    val sleepReminderMinutes: Int = 22 * 60,
    /** travel mode: adopt a moved GPS location (> 50 km) on app open / refresh */
    val travelOn: Boolean = false,
    /** Hijri occasions: remind on the evening before each occasion starts (about 14 a year) */
    val occasionsOn: Boolean = true,
    /** also remind on the morning of the occasion itself */
    val occasionsDayOn: Boolean = false,
    /** «مسجدي» master switch: iqama offsets of the user's usual masjid */
    val iqamaOn: Boolean = false,
    /** iqama offset in minutes after the adhan per prayer (index = Prayer.ordinal; 0 = no iqama shown/alerted; Sunrise unused) */
    val iqamaOffsets: List<Int> = List(6) { 0 },
    /** minutes before the iqama for its alert (0 = alert at iqama time) */
    val iqamaRemindMin: Int = 0,
    /** Friday khutbah time as minutes since midnight (shown in «مسجدي»; display only, no alarm) */
    val khutbahMin: Int = 12 * 60 + 30,
    /** post-prayer unmute reminder per prayer (index = Prayer.ordinal; minutes after the prayer, 0 = off).
     *  Shown inside the auto-silent section: the phone silences at the adhan and this alert later
     *  reminds the user to restore the ringer. */
    val unmuteMin: List<Int> = List(6) { 0 },
) { companion object { val DEFAULT_ALERTS = listOf(AlertMode.ADHAN, AlertMode.OFF, AlertMode.ADHAN, AlertMode.ADHAN, AlertMode.ADHAN, AlertMode.ADHAN) } }

class SettingsRepo(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    init { migrate() }
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state
    /** called after every persisted change (used to re-arm alarms) */
    var onChange: ((AppSettings) -> Unit)? = null

    private inline fun <reified E : Enum<E>> enumOr(key: String, def: E): E =
        sp.getString(key, null)?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: def

    /**
     * Schema 2 (1.0.1): alert/sound prefs written by earlier installs (incl. ones restored by Android
     * auto-backup from a previous install) are reset once to the defaults: Fajr..Isha = adhan sound, Sunrise off.
     */
    private fun migrate() {
        if (sp.getInt("schema", 0) >= SCHEMA) return
        sp.edit().apply {
            for (i in 0 until 6) { remove("alert_$i"); remove("sound_$i") }
            putInt("schema", SCHEMA)
        }.commit()
    }

    private fun load(): AppSettings {
        val place = sp.getString("place_id", null)?.let { id ->
            if (id == "gps") Place("gps", sp.getString("gps_ar", "")!!, sp.getString("gps_en", "")!!,
                sp.getFloat("gps_lat", 0f).toDouble(), sp.getFloat("gps_lon", 0f).toDouble(), java.time.ZoneId.systemDefault().id)
            else Cities.byId(id)
        } ?: Cities.default
        val mDev = sp.getBoolean("manual_dev_zone", true)
        val manual = if (sp.getBoolean("manual_on", false)) Place(com.midroid.prayertimes.domain.ManualCoords.ID,
            sp.getString("manual_ar", "")!!, sp.getString("manual_en", "")!!,
            java.lang.Double.longBitsToDouble(sp.getLong("manual_lat", 0)), java.lang.Double.longBitsToDouble(sp.getLong("manual_lon", 0)),
            if (mDev) java.time.ZoneId.systemDefault().id else (sp.getString("manual_zone", null)?.takeIf { z -> runCatching { java.time.ZoneId.of(z) }.isSuccess } ?: java.time.ZoneId.systemDefault().id)) else null
        return AppSettings(manual = manual, manualDeviceZone = mDev,
            calc = CalcSettings(
                method = enumOr("method", Method.OMAN), asr = enumOr("asr", Asr.SHAFI), highLat = enumOr("highlat", HighLat.NONE),
                adjustments = List(6) { sp.getInt("adj_$it", 0) },
            ),
            place = manual ?: place, hijriAdjust = sp.getInt("hijri_adj", 0), theme = enumOr("theme", ThemeMode.SYSTEM).let { if (it == ThemeMode.GOLD) ThemeMode.DARK else it },
            alerts = List(6) { i -> sp.getString("alert_$i", null)?.let { v -> AlertMode.entries.firstOrNull { it.name == v } } ?: AppSettings.DEFAULT_ALERTS[i] },
            reminderMinutes = sp.getInt("reminder_min", 0),
            sounds = List(6) { i -> enumOr("sound_$i", SoundChoice.ADHAN) },
            customUri = sp.getString("custom_uri", null), customName = sp.getString("custom_name", null),
            autoSilent = sp.getBoolean("auto_silent", false), silentMinutes = sp.getInt("silent_min", 20), silentVibrate = sp.getBoolean("silent_vibrate", true),
            adhkarAm = sp.getBoolean("adhkar_am", false), adhkarAmOffset = sp.getInt("adhkar_am_off", 30),
            adhkarPm = sp.getBoolean("adhkar_pm", false), adhkarPmOffset = sp.getInt("adhkar_pm_off", 30),
            ramadanOn = sp.getBoolean("ramadan_on", true), imsakOffsetMin = sp.getInt("imsak_off", 10),
            imsakReminderMin = sp.getInt("imsak_rem", 0),
            fastWhite = sp.getBoolean("fast_white", false), fastWeekly = sp.getBoolean("fast_weekly", false),
            fastAfterIshaMin = sp.getInt("fast_isha_off", 30),
            fridayOn = sp.getBoolean("friday_on", false), fridayMinutes = sp.getInt("friday_min", 9 * 60),
            sleepReminderOn = sp.getBoolean("sleep_on", false), sleepReminderMinutes = sp.getInt("sleep_min", 22 * 60),
            travelOn = sp.getBoolean("travel_on", false),
            occasionsOn = sp.getBoolean("occasions_on", true), occasionsDayOn = sp.getBoolean("occasions_day_on", false),
            iqamaOn = sp.getBoolean("iqama_on", false),
            iqamaOffsets = List(6) { sp.getInt("iqama_off_$it", 0) },
            iqamaRemindMin = sp.getInt("iqama_remind", 0),
            khutbahMin = sp.getInt("khutbah_min", 12 * 60 + 30),
            unmuteMin = List(6) { sp.getInt("unmute_$it", 0) },
        )
    }

    companion object { const val SCHEMA = 2 }

    /** Set (or with null, clear) manual coordinates. Clearing returns to the saved GPS/city place. */
    fun setManual(p: Place?, deviceZone: Boolean) = update { it.copy(manual = p, manualDeviceZone = deviceZone, place = p ?: basePlace()) }

    private fun basePlace(): Place = sp.getString("place_id", null)?.let { id ->
        if (id == "gps") Place("gps", sp.getString("gps_ar", "")!!, sp.getString("gps_en", "")!!,
            sp.getFloat("gps_lat", 0f).toDouble(), sp.getFloat("gps_lon", 0f).toDouble(), java.time.ZoneId.systemDefault().id)
        else Cities.byId(id)
    } ?: Cities.default

    fun update(f: (AppSettings) -> AppSettings) {
        val r = f(_state.value)
        // manual coordinates win over a GPS fix or a picked city until cleared
        val n = if (r.manual != null && r.place != r.manual) {
            if (r.place.id != com.midroid.prayertimes.domain.ManualCoords.ID) savePlace(r.place)
            r.copy(place = r.manual)
        } else r
        sp.edit().apply {
            putBoolean("manual_on", n.manual != null); putBoolean("manual_dev_zone", n.manualDeviceZone)
            n.manual?.let { m -> putString("manual_ar", m.nameAr); putString("manual_en", m.nameEn)
                putLong("manual_lat", java.lang.Double.doubleToRawLongBits(m.lat)); putLong("manual_lon", java.lang.Double.doubleToRawLongBits(m.lon)); putString("manual_zone", m.zone) }
            putString("method", n.calc.method.name); putString("asr", n.calc.asr.name); putString("highlat", n.calc.highLat.name)
            n.calc.adjustments.forEachIndexed { i, v -> putInt("adj_$i", v) }
            putInt("hijri_adj", n.hijriAdjust); putString("theme", n.theme.name)
            n.alerts.forEachIndexed { i, v -> putString("alert_$i", v.name) }
            putInt("reminder_min", n.reminderMinutes)
            n.sounds.forEachIndexed { i, v -> putString("sound_$i", v.name) }
            putString("custom_uri", n.customUri); putString("custom_name", n.customName)
            putBoolean("auto_silent", n.autoSilent); putInt("silent_min", n.silentMinutes); putBoolean("silent_vibrate", n.silentVibrate)
            putBoolean("adhkar_am", n.adhkarAm); putInt("adhkar_am_off", n.adhkarAmOffset); putBoolean("adhkar_pm", n.adhkarPm); putInt("adhkar_pm_off", n.adhkarPmOffset)
            putBoolean("ramadan_on", n.ramadanOn); putInt("imsak_off", n.imsakOffsetMin); putInt("imsak_rem", n.imsakReminderMin)
            putBoolean("fast_white", n.fastWhite); putBoolean("fast_weekly", n.fastWeekly); putInt("fast_isha_off", n.fastAfterIshaMin)
            putBoolean("friday_on", n.fridayOn); putInt("friday_min", n.fridayMinutes)
            putBoolean("sleep_on", n.sleepReminderOn); putInt("sleep_min", n.sleepReminderMinutes)
            putBoolean("travel_on", n.travelOn)
            putBoolean("occasions_on", n.occasionsOn); putBoolean("occasions_day_on", n.occasionsDayOn)
            putBoolean("iqama_on", n.iqamaOn)
            n.iqamaOffsets.forEachIndexed { i, v -> putInt("iqama_off_$i", v) }
            putInt("iqama_remind", n.iqamaRemindMin); putInt("khutbah_min", n.khutbahMin)
            n.unmuteMin.forEachIndexed { i, v -> putInt("unmute_$i", v) }
        }.apply()
        if (n.place.id != com.midroid.prayertimes.domain.ManualCoords.ID) savePlace(n.place)
        _state.value = n
        onChange?.invoke(n)
    }

    private fun savePlace(p: Place) = sp.edit().apply {
        putString("place_id", p.id)
        if (p.id == "gps") {
            putString("gps_ar", p.nameAr); putString("gps_en", p.nameEn)
            putFloat("gps_lat", p.lat.toFloat()); putFloat("gps_lon", p.lon.toFloat()); putString("gps_zone", p.zone)
        }
    }.apply()

    /** GPS place follows the device time zone (called on TIMEZONE_CHANGED); manual cities keep their own zone. */
    fun syncGpsZone() {
        val z = java.time.ZoneId.systemDefault().id
        val st = _state.value
        if (st.manual != null) { if (st.manualDeviceZone && st.manual.zone != z) st.manual.copy(zone = z).let { m -> update { it.copy(manual = m, place = m) } } }
        else if (st.place.id == "gps" && st.place.zone != z) update { it.copy(place = it.place.copy(zone = z)) }
    }
}
