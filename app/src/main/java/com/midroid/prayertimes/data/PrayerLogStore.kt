package com.midroid.prayertimes.data

import android.content.Context
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerLog
import com.midroid.prayertimes.domain.PrayerMark
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/** Snapshot of the prayer log: marks per day, excused days, and the remaining qada debt. */
data class PrayerLogState(
    val marks: Map<LocalDate, Map<Prayer, PrayerMark>> = emptyMap(),
    val excused: Set<LocalDate> = emptySet(),
    val qadaDebt: Int = 0,
)

/**
 * Prayer-log persistence in its own prefs (like the silencer/notif-log stores):
 * one compact string per day ("m_<epochDay>" = 5 chars in [PrayerLog.PRAYERS] order,
 * 0 = unmarked, 1 = on time, 2 = qada), "x_<epochDay>" for excused days, "qada_debt" int.
 */
class PrayerLogStore(context: Context) {
    private val sp = context.getSharedPreferences("prayer_log", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<PrayerLogState> = _state

    private fun load(): PrayerLogState {
        val marks = mutableMapOf<LocalDate, Map<Prayer, PrayerMark>>()
        val excused = mutableSetOf<LocalDate>()
        for (key in sp.all.keys) {
            val day = key.removePrefix("m_").removePrefix("x_").toLongOrNull() ?: continue
            val date = LocalDate.ofEpochDay(day)
            when {
                key.startsWith("m_") -> {
                    val raw = sp.getString(key, null) ?: continue
                    val dayMarks = PrayerLog.PRAYERS.mapIndexedNotNull { i, p ->
                        when (raw.getOrNull(i)) {
                            '1' -> p to PrayerMark.ON_TIME
                            '2' -> p to PrayerMark.QADA
                            else -> null
                        }
                    }.toMap()
                    if (dayMarks.isNotEmpty()) marks[date] = dayMarks
                }
                key.startsWith("x_") -> if (sp.getBoolean(key, false)) excused += date
            }
        }
        return PrayerLogState(marks, excused, sp.getInt("qada_debt", 0))
    }

    private fun saveDay(date: LocalDate, dayMarks: Map<Prayer, PrayerMark>) {
        val raw = PrayerLog.PRAYERS.joinToString("") { p ->
            when (dayMarks[p]) { PrayerMark.ON_TIME -> "1"; PrayerMark.QADA -> "2"; else -> "0" }
        }
        sp.edit().putString("m_${date.toEpochDay()}", raw).apply()
    }

    /** Cycle one prayer's mark (unmarked -> on time -> qada -> unmarked); a qada mark pays off the debt. */
    fun cycle(date: LocalDate, prayer: Prayer) {
        val cur = _state.value
        val dayMarks = cur.marks[date].orEmpty()
        val old = dayMarks[prayer] ?: PrayerMark.NONE
        val new = PrayerLog.next(old)
        val updated = dayMarks.toMutableMap().apply { if (new == PrayerMark.NONE) remove(prayer) else put(prayer, new) }
        saveDay(date, updated)
        val debt = PrayerLog.applyDebt(cur.qadaDebt, old, new)
        sp.edit().putInt("qada_debt", debt).apply()
        _state.value = cur.copy(
            marks = cur.marks.toMutableMap().apply { if (updated.isEmpty()) remove(date) else put(date, updated) },
            qadaDebt = debt,
        )
    }

    fun setExcused(date: LocalDate, value: Boolean) {
        sp.edit().putBoolean("x_${date.toEpochDay()}", value).apply()
        val cur = _state.value
        _state.value = cur.copy(excused = if (value) cur.excused + date else cur.excused - date)
    }

    /** Manual adjustment of the qada debt (the user adds prayers he knows he missed). */
    fun setDebt(value: Int) {
        val v = value.coerceAtLeast(0)
        sp.edit().putInt("qada_debt", v).apply()
        _state.value = _state.value.copy(qadaDebt = v)
    }
}
