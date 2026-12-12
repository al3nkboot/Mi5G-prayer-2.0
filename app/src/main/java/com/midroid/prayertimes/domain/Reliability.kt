package com.midroid.prayertimes.domain

/** Device makers whose battery managers are known to delay or kill adhan alarms. */
enum class Manufacturer { XIAOMI, HUAWEI, SAMSUNG, OPPO, VIVO, OTHER }

/** Maps [android.os.Build.MANUFACTURER] (or a brand string) to guidance; sub-brands fold into their parent. */
fun manufacturerOf(raw: String?): Manufacturer {
    val b = raw?.lowercase().orEmpty()
    fun any(vararg names: String) = names.any { it in b }
    return when {
        any("xiaomi", "redmi", "poco") -> Manufacturer.XIAOMI
        any("huawei", "honor") -> Manufacturer.HUAWEI
        any("samsung") -> Manufacturer.SAMSUNG
        any("oppo", "realme", "oneplus") -> Manufacturer.OPPO
        any("vivo", "iqoo") -> Manufacturer.VIVO
        else -> Manufacturer.OTHER
    }
}

/** Snapshot of everything that can delay or silence the adhan, for the reliability assistant. */
data class ReliabilityChecks(
    val exactAlarm: Boolean,
    val notifications: Boolean,
    val batteryExempt: Boolean,
    /** auto-silent is on, so Do Not Disturb policy access matters */
    val dndNeeded: Boolean,
    val dndGranted: Boolean,
) {
    val actionCount: Int get() = listOf(
        !exactAlarm, !notifications, !batteryExempt, dndNeeded && !dndGranted,
    ).count { it }
    val allOk: Boolean get() = actionCount == 0
}

data class NotifLogEntry(val atMillis: Long, val title: String)

/** Pure logic for the recent-notification log: newest [MAX] kept, one "millis<TAB>title" per line. */
object NotifLog {
    const val MAX = 20

    private fun sanitize(title: String) = title.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()

    fun append(entries: List<NotifLogEntry>, entry: NotifLogEntry): List<NotifLogEntry> =
        (entries + entry.copy(title = sanitize(entry.title))).takeLast(MAX)

    fun encode(entries: List<NotifLogEntry>): String =
        entries.takeLast(MAX).joinToString("\n") { "${it.atMillis}\t${sanitize(it.title)}" }

    /** Tolerant: malformed lines are skipped, the result is trimmed to the newest [MAX]. */
    fun decode(raw: String?): List<NotifLogEntry> =
        raw?.lineSequence()?.mapNotNull { line ->
            val i = line.indexOf('\t')
            if (i <= 0) null else line.substring(0, i).toLongOrNull()
                ?.let { NotifLogEntry(it, line.substring(i + 1)) }
        }?.toList()?.takeLast(MAX) ?: emptyList()
}
