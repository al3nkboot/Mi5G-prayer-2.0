package com.midroid.prayertimes.update

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.stringResource
import com.midroid.prayertimes.R

const val UPDATE_URL =
    "https://github.com/al3nkboot/Mi5G-prayer-2.0/releases/latest/download/update.json"

/** Newer release advertised by update.json. Notes are kept in both languages; the UI picks one. */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notesAr: String,
    val notesEn: String,
) {
    fun notes(arabic: Boolean) = if (arabic) notesAr else notesEn
}

/** Flavour-supplied. The play stub returns null / does nothing. Failures are silent (null). */
interface UpdateChecker {
    suspend fun check(manual: Boolean = false): UpdateInfo?
    fun download(info: UpdateInfo)
}

val LocalUpdateChecker = compositionLocalOf<UpdateChecker?> { null }

/** Parses the update.json format; null on any problem. Shared so both flavours agree on it. */
fun parseUpdateJson(json: String): UpdateInfo? = runCatching {
    val o = org.json.JSONObject(json)
    val code = o.getInt("versionCode").takeIf { it > 0 } ?: return null
    val apk = o.optString("apk", "").trim().takeIf { it.isNotEmpty() } ?: return null
    UpdateInfo(
        versionCode = code,
        versionName = o.optString("versionName", "").trim(),
        apkUrl = apk,
        notesAr = o.optString("notes_ar", "").trim(),
        notesEn = o.optString("notes_en", "").trim(),
    )
}.getOrNull()

/** Eastern Arabic digits when the UI is Arabic, like the rest of the app. */
fun localizeDigits(s: String, arabic: Boolean): String {
    if (!arabic) return s
    val out = StringBuilder(s.length)
    for (c in s) out.append(if (c in '0'..'9') '٠' + (c - '0') else c)
    return out.toString()
}

@Composable
fun UpdateDialog(info: UpdateInfo, arabic: Boolean, onDownload: () -> Unit, onDismiss: () -> Unit) {
    val version = localizeDigits(info.versionName.ifEmpty { info.versionCode.toString() }, arabic)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_title, version)) },
        text = { Text(info.notes(arabic)) },
        confirmButton = {
            TextButton(onClick = onDownload) {
                Text(stringResource(R.string.update_download))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_later)) }
        },
    )
}
