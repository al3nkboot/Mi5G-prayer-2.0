package com.midroid.prayertimes.data

import android.content.Context
import com.midroid.prayertimes.domain.Khatma
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/** Khatma plan state: daily amount, pages read so far, and the day the last portion was logged. */
data class KhatmaState(
    val dailyPages: Int = Khatma.DEFAULT_DAILY,
    val readPages: Int = 0,
    val lastReadEpochDay: Long = -1,
    val startedEpochDay: Long = -1,
)

/** Khatma persistence in its own prefs (like the other small feature stores). */
class KhatmaStore(context: Context) {
    private val sp = context.getSharedPreferences("khatma", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(KhatmaState(
        dailyPages = Khatma.clampDaily(sp.getInt("daily", Khatma.DEFAULT_DAILY)),
        readPages = sp.getInt("read", 0).coerceIn(0, Khatma.TOTAL_PAGES),
        lastReadEpochDay = sp.getLong("last", -1),
        startedEpochDay = sp.getLong("started", -1),
    ))
    val state: StateFlow<KhatmaState> = _state

    fun setDaily(pages: Int) {
        val v = Khatma.clampDaily(pages)
        sp.edit().putInt("daily", v).apply()
        _state.value = _state.value.copy(dailyPages = v)
    }

    /** Log today's portion once per day; returns false when today was already logged or the khatma is done. */
    fun logToday(today: LocalDate): Boolean {
        val cur = _state.value
        val epoch = today.toEpochDay()
        if (cur.lastReadEpochDay == epoch || Khatma.isDone(cur.readPages)) return false
        val read = Khatma.afterDailyPortion(cur.readPages, cur.dailyPages)
        sp.edit().putInt("read", read).putLong("last", epoch)
            .putLong("started", if (cur.startedEpochDay < 0) epoch else cur.startedEpochDay).apply()
        _state.value = cur.copy(readPages = read, lastReadEpochDay = epoch,
            startedEpochDay = if (cur.startedEpochDay < 0) epoch else cur.startedEpochDay)
        return true
    }

    /** Manual progress correction (e.g. pages read outside the plan). */
    fun setRead(pages: Int) {
        val v = pages.coerceIn(0, Khatma.TOTAL_PAGES)
        sp.edit().putInt("read", v).apply()
        _state.value = _state.value.copy(readPages = v)
    }

    fun reset() {
        sp.edit().clear().apply()
        _state.value = KhatmaState()
    }
}
