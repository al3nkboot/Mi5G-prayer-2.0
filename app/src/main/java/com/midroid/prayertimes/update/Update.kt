package com.midroid.prayertimes.update

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.stringResource
import com.midroid.prayertimes.R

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
