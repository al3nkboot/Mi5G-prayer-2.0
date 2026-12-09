package com.midroid.prayertimes.update

import android.app.DownloadManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.midroid.prayertimes.BuildConfig
import com.midroid.prayertimes.R
import com.midroid.prayertimes.notify.Notifier
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PREFS = "update"
private const val KEY_LAST_CHECK = "last_check_ms"
private const val KEY_DOWNLOAD_ID = "download_id"
private const val KEY_FILE = "file"
private const val DAY_MS = 24L * 60 * 60 * 1000

/** GitHub flavour: checks update.json over HTTPS, downloads the APK, opens the installer. */
class FlavorUpdateChecker(private val app: Context) : UpdateChecker {
    override suspend fun check(manual: Boolean): UpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (!manual && System.currentTimeMillis() - prefs.getLong(KEY_LAST_CHECK, 0) < DAY_MS) {
                return@withContext null
            }
            prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
            val conn = (URL(UPDATE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                instanceFollowRedirects = true
            }
            try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                val json = conn.inputStream.bufferedReader().use { it.readText() }.take(64 * 1024)
                parseUpdateJson(json)?.takeIf { it.versionCode > BuildConfig.VERSION_CODE }
            } finally {
                conn.disconnect()
            }
        } catch (_: Throwable) {
            null // silent: no connection or any failure shows nothing
        }
    }

    override fun download(info: UpdateInfo) {
        try {
            val name = "mi5g-prayer-${info.versionCode}.apk"
            val req = DownloadManager.Request(Uri.parse(info.apkUrl))
                .setTitle(name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setMimeType("application/vnd.android.package-archive")
                .setDestinationInExternalFilesDir(app, Environment.DIRECTORY_DOWNLOADS, name)
            val dm = app.getSystemService(DownloadManager::class.java) ?: return
            val id = dm.enqueue(req)
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(KEY_DOWNLOAD_ID, id).putString(KEY_FILE, name).apply()
        } catch (_: Throwable) {
            // silent
        }
    }
}

/** Launched by DownloadManager when our APK finishes downloading. */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        try {
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (id != prefs.getLong(KEY_DOWNLOAD_ID, -2)) return
            val name = prefs.getString(KEY_FILE, null) ?: return
            val file = File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), name)
            if (!file.isFile) return
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
            val view = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (Notifier.canPost(ctx)) {
                Notifier.channels(ctx)
                val contentIntent = PendingIntent.getActivity(
                    ctx,
                    2600,
                    view,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                Notifier.post(
                    ctx,
                    2600,
                    Notifier.base(
                        ctx,
                        Notifier.CH_REMIND,
                        ctx.getString(R.string.update_ready_title),
                        ctx.getString(R.string.update_ready_body),
                    ).setContentIntent(contentIntent),
                )
            }
        } catch (_: Throwable) {
            // silent
        }
    }
}

@Composable
fun ProvideUpdateChecker(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val checker = remember { FlavorUpdateChecker(ctx.applicationContext) }
    CompositionLocalProvider(LocalUpdateChecker provides checker, content = content)
}
