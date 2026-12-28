package com.midroid.prayertimes.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.midroid.prayertimes.R
import com.midroid.prayertimes.data.AppSettings
import com.midroid.prayertimes.domain.AlertMode
import com.midroid.prayertimes.domain.Manufacturer
import com.midroid.prayertimes.domain.ReliabilityChecks
import com.midroid.prayertimes.domain.manufacturerOf
import com.midroid.prayertimes.notify.AdhanService
import com.midroid.prayertimes.notify.Alarms
import com.midroid.prayertimes.notify.NotifLogStore
import com.midroid.prayertimes.notify.Notifier
import com.midroid.prayertimes.notify.Silencer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Adhan reliability assistant: checks everything that can delay/silence the adhan and links to each fix. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReliabilityScreen(s: AppSettings, onGrantNotif: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val checks = remember(tick, s.autoSilent) {
        ReliabilityChecks(
            exactAlarm = Alarms.canExact(ctx),
            notifications = Notifier.notificationsEnabled(ctx),
            batteryExempt = ctx.getSystemService(PowerManager::class.java)
                .isIgnoringBatteryOptimizations(ctx.packageName),
            dndNeeded = s.autoSilent,
            dndGranted = Silencer.allowed(ctx),
        )
    }
    val log = remember(tick) { NotifLogStore.read(ctx).reversed() }
    val maker = remember { manufacturerOf(Build.MANUFACTURER) }
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = {
        TopAppBar(title = { Text(stringResource(R.string.reliability_title)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(horizontal = Oasis.gapLg).padding(vertical = Oasis.gapMd)) {
            Text(stringResource(R.string.reliability_intro), Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Card(Modifier.fillMaxWidth().padding(top = 12.dp).testTag("reliability_summary"),
                shape = Oasis.shapeMd,
                colors = CardDefaults.cardColors(containerColor =
                    if (checks.allOk) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer)) {
                Text(
                    if (checks.allOk) stringResource(R.string.reliability_all_ok)
                    else stringResource(R.string.reliability_needs_action, checks.actionCount),
                    Modifier.padding(Oasis.gapLg), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            CheckRow(R.string.exact_title, R.string.reliability_exact_desc, checks.exactAlarm, "reliability_exact") {
                openSettings(ctx, if (Build.VERSION.SDK_INT >= 31)
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")) else null)
            }
            CheckRow(R.string.notifications, R.string.reliability_notif_desc, checks.notifications, "reliability_notif") {
                // runtime permission first (Android 13+); if already granted but switched off, go to settings
                if (!Notifier.canPost(ctx)) onGrantNotif()
                else openSettings(ctx, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
            }
            CheckRow(R.string.reliability_battery, R.string.reliability_battery_desc, checks.batteryExempt, "reliability_battery") {
                // the list screen needs no extra permission; the direct request intent would (Play-restricted)
                openSettings(ctx, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
            if (checks.dndNeeded) CheckRow(R.string.reliability_dnd, R.string.reliability_dnd_desc, checks.dndGranted, "reliability_dnd") {
                openSettings(ctx, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }
            SectionTitle(R.string.reliability_mfr_title)
            Text(stringResource(maker.guidanceRes()), style = MaterialTheme.typography.bodyMedium)
            SectionTitle(R.string.reliability_test)
            Text(stringResource(R.string.reliability_test_note), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            val testTitle = stringResource(R.string.reliability_test_title)
            Row(Modifier.padding(top = Oasis.gapSm), horizontalArrangement = Arrangement.spacedBy(Oasis.gapSm)) {
                Button(onClick = {
                    val i = s.alerts.indexOfFirst { it == AlertMode.ADHAN }.takeIf { it >= 0 } ?: 4
                    runCatching {
                        ContextCompat.startForegroundService(ctx, Intent(ctx, AdhanService::class.java)
                            .putExtra(AdhanService.EXTRA_TITLE, testTitle)
                            .putExtra(AdhanService.EXTRA_SOUND, s.sounds[i].name))
                    }
                }, Modifier.testTag("reliability_test_adhan"), shape = Oasis.shapeMd) { Text(stringResource(R.string.reliability_test)) }
                OutlinedButton(onClick = {
                    runCatching { ctx.startService(Intent(ctx, AdhanService::class.java).setAction(AdhanService.ACTION_STOP)) }
                }, shape = Oasis.shapeMd) { Text(stringResource(R.string.stop)) }
            }
            SectionTitle(R.string.reliability_log_title)
            if (log.isEmpty()) Text(stringResource(R.string.reliability_log_empty), style = MaterialTheme.typography.bodyMedium)
            else {
                val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
                log.forEach { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = Oasis.gapXs)) {
                        Text(fmt.format(Date(e.atMillis)), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(Oasis.gapSm))
                        Text(e.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun Manufacturer.guidanceRes(): Int = when (this) {
    Manufacturer.XIAOMI -> R.string.mfr_xiaomi
    Manufacturer.HUAWEI -> R.string.mfr_huawei
    Manufacturer.SAMSUNG -> R.string.mfr_samsung
    Manufacturer.OPPO -> R.string.mfr_oppo
    Manufacturer.VIVO -> R.string.mfr_vivo
    Manufacturer.OTHER -> R.string.mfr_other
}

/** Opens [intent], falling back to this app's system details page. */
private fun openSettings(ctx: Context, intent: Intent?) {
    val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
    if (intent == null || runCatching { ctx.startActivity(intent) }.isFailure) runCatching { ctx.startActivity(fallback) }
}

@Composable
private fun SectionTitle(res: Int) {
    Text(stringResource(res), Modifier.padding(top = Oasis.gapXl, bottom = Oasis.gapXs),
        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
}

@Composable
private fun CheckRow(titleRes: Int, descRes: Int, ok: Boolean, tag: String, onFix: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(top = Oasis.gapMd).clip(Oasis.shapeMd).background(c.surface).border(1.dp, c.outlineVariant, Oasis.shapeMd).padding(Oasis.gapMd).testTag(tag), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(titleRes), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            Text(stringResource(descRes), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(if (ok) R.string.reliability_ok else R.string.reliability_off),
                style = MaterialTheme.typography.labelLarge,
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        }
        if (!ok) TextButton(onClick = onFix) { Text(stringResource(R.string.open_settings)) }
    }
}
