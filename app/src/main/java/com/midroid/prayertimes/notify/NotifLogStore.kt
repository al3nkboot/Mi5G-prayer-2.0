package com.midroid.prayertimes.notify

import android.content.Context
import com.midroid.prayertimes.domain.NotifLog
import com.midroid.prayertimes.domain.NotifLogEntry

/** Persists the last fired notifications (see [NotifLog]) so the reliability assistant can show them. */
object NotifLogStore {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("notif_log", Context.MODE_PRIVATE)

    /** Oldest first. */
    fun read(ctx: Context): List<NotifLogEntry> = NotifLog.decode(sp(ctx).getString("entries", null))

    fun record(ctx: Context, title: String?, atMillis: Long = System.currentTimeMillis()) {
        if (title.isNullOrBlank()) return
        runCatching {
            val next = NotifLog.append(read(ctx), NotifLogEntry(atMillis, title))
            sp(ctx).edit().putString("entries", NotifLog.encode(next)).apply()
        }
    }
}
