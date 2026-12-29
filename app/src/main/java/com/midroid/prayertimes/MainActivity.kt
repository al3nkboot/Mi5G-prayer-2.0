package com.midroid.prayertimes

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.midroid.prayertimes.notify.Alarms
import com.midroid.prayertimes.notify.Notifier
import com.midroid.prayertimes.ui.ExactAlarmScreen
import com.midroid.prayertimes.ui.Perms
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.prayertimes.data.Locator
import com.midroid.prayertimes.ui.CityScreen
import com.midroid.prayertimes.ui.HomeScreen
import com.midroid.prayertimes.ui.PrayerTheme
import com.midroid.prayertimes.ui.SettingsScreen
import com.midroid.prayertimes.ui.isArabic
import com.midroid.prayertimes.update.LocalUpdateChecker
import com.midroid.prayertimes.update.ProvideUpdateChecker
import com.midroid.prayertimes.update.UpdateDialog
import com.midroid.prayertimes.update.UpdateInfo
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

enum class Screen { HOME, CITY, SETTINGS, EXACT, QIBLA, ABOUT, ADHKAR, TASBIH, ZAKAT, MANUAL, MONTHLY, OCCASIONS, RELIABILITY, LOG, KHATMA, MASJID }

class MainActivity : AppCompatActivity() {
    /** adhkar tab requested by a reminder notification, consumed by the composition */
    private val openTab = mutableStateOf<Int?>(null)
    private val openOccasions = mutableStateOf(false)
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); readTab(intent) }
    private fun readTab(i: Intent?) {
        i?.getIntExtra(EXTRA_ADHKAR_TAB, -1)?.takeIf { it >= 0 }?.let { openTab.value = it; i.removeExtra(EXTRA_ADHKAR_TAB) }
        if (i?.getBooleanExtra(EXTRA_OCCASIONS, false) == true) { openOccasions.value = true; i.removeExtra(EXTRA_OCCASIONS) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) readTab(intent)
        enableEdgeToEdge()
        val repo = (application as PrayerApp).settings
        setContent {
            ProvideUpdateChecker {
            val s by repo.state.collectAsStateWithLifecycle()
            var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
            var adhkarTab by rememberSaveable { mutableStateOf(0) }
            LaunchedEffect(openTab.value) { openTab.value?.let { adhkarTab = it; screen = Screen.ADHKAR; openTab.value = null } }
            LaunchedEffect(openOccasions.value) { if (openOccasions.value) { screen = Screen.OCCASIONS; openOccasions.value = false } }
            var now by remember { mutableStateOf(ZonedDateTime.now(PrayerApp.clock)) }
            LaunchedEffect(Unit) {
                while (ticking) { now = ZonedDateTime.now(PrayerApp.clock); delay(1000L - System.currentTimeMillis() % 1000L) }
            }
            val ctx = LocalContext.current
            fun readPerms() = Perms(Notifier.canPost(ctx), Alarms.canExact(ctx), com.midroid.prayertimes.notify.Silencer.allowed(ctx))
            var perms by remember { mutableStateOf(readPerms()) }
            val owner = LocalLifecycleOwner.current
            DisposableEffect(owner) {
                val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) { perms = readPerms(); com.midroid.prayertimes.data.TravelCheck.checkAndApply(ctx); runCatching { Alarms.reschedule(ctx) }; com.midroid.prayertimes.widget.Widgets.refresh(ctx) } }
                owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs) }
            }
            val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { perms = readPerms(); runCatching { Alarms.reschedule(ctx) } }
            val askNotif = { if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            val prefs = remember { ctx.getSharedPreferences("ui", MODE_PRIVATE) }
            LaunchedEffect(Unit) {
                if (askOnStart && !prefs.getBoolean("asked_notif", false) && !perms.notifications && Build.VERSION.SDK_INT >= 33) {
                    prefs.edit().putBoolean("asked_notif", true).apply(); askNotif()
                }
            }
            val openExact = {
                if (Build.VERSION.SDK_INT >= 31) runCatching {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                }
                Unit
            }
            val openDnd = { runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }; Unit }
            // الوضع الداكن دائمًا داكن: أيقونات شريط فاتحة حتى لو كان النظام فاتحًا
            LaunchedEffect(s.theme) { val darkMode = s.theme == com.midroid.prayertimes.data.ThemeMode.DARK || s.theme == com.midroid.prayertimes.data.ThemeMode.GOLD; if (darkMode) enableEdgeToEdge(androidx.activity.SystemBarStyle.dark(0), androidx.activity.SystemBarStyle.dark(0)) else enableEdgeToEdge() }
            PrayerTheme(s.theme) {
                val checker = LocalUpdateChecker.current
                var pendingUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
                LaunchedEffect(checker) { pendingUpdate = checker?.check() }
                val arabic = isArabic()
                Surface {
                    BackHandler(screen != Screen.HOME) { screen = Screen.HOME }
                    when (screen) {
                        Screen.HOME -> HomeScreen(s, now, perms, onCity = { screen = Screen.CITY }, onSettings = { screen = Screen.SETTINGS },
                            onExact = openExact, onGrantNotif = askNotif, onQibla = { screen = Screen.QIBLA }, onAdhkar = { screen = Screen.ADHKAR },
                            onTasbih = { screen = Screen.TASBIH }, onZakat = { screen = Screen.ZAKAT }, onMonthly = { screen = Screen.MONTHLY },
                            onOccasions = { screen = Screen.OCCASIONS }, onLog = { screen = Screen.LOG }, onKhatma = { screen = Screen.KHATMA },
                            onMasjid = { screen = Screen.MASJID })
                        Screen.LOG -> com.midroid.prayertimes.ui.PrayerLogScreen(s) { screen = Screen.HOME }
                        Screen.KHATMA -> com.midroid.prayertimes.ui.KhatmaScreen(s) { screen = Screen.HOME }
                        Screen.MASJID -> com.midroid.prayertimes.ui.MasjidScreen(s, repo::update) { screen = Screen.HOME }
                        Screen.MONTHLY -> com.midroid.prayertimes.ui.MonthScreen(s) { screen = Screen.HOME }
                        Screen.OCCASIONS -> com.midroid.prayertimes.ui.OccasionsScreen(s, repo::update) { screen = Screen.HOME }
                        Screen.TASBIH -> com.midroid.prayertimes.ui.TasbihScreen { screen = Screen.HOME }
                        Screen.ZAKAT -> com.midroid.prayertimes.ui.ZakatScreen { screen = Screen.HOME }
                        Screen.SETTINGS -> SettingsScreen(s, perms, repo::update, onExact = { screen = Screen.EXACT }, onGrantNotif = askNotif, onAbout = { screen = Screen.ABOUT }, onDnd = openDnd, onReliability = { screen = Screen.RELIABILITY }) { screen = Screen.HOME }
                        Screen.RELIABILITY -> com.midroid.prayertimes.ui.ReliabilityScreen(s, onGrantNotif = askNotif) { screen = Screen.SETTINGS }
                        Screen.ADHKAR -> com.midroid.prayertimes.ui.AdhkarScreen(adhkarTab, { adhkarTab = it }) { screen = Screen.HOME }
                        Screen.ABOUT -> com.midroid.prayertimes.ui.AboutScreen(BuildConfig.VERSION_NAME, onBack = { screen = Screen.SETTINGS }, onUpdateFound = { pendingUpdate = it })
                        Screen.QIBLA -> com.midroid.prayertimes.ui.QiblaScreen(s.place) { screen = Screen.HOME }
                        Screen.EXACT -> ExactAlarmScreen(perms.exact, onOpenSettings = openExact) { screen = Screen.HOME }
                        Screen.CITY -> CityRoute(s.place, onDone = { screen = Screen.HOME }, pick = { p -> repo.update { it.copy(place = p) } }, manualActive = s.manual != null, onManual = { screen = Screen.MANUAL })
                        Screen.MANUAL -> com.midroid.prayertimes.ui.ManualCoordsScreen(s.manual, s.manualDeviceZone, onSave = { p, dev -> repo.setManual(p, dev) }) { screen = Screen.HOME }
                    }
                }
                pendingUpdate?.let { info ->
                    UpdateDialog(info, arabic,
                        onDownload = { checker?.download(info); pendingUpdate = null },
                        onDismiss = { pendingUpdate = null })
                }
            }
            }
        }
    }

    companion object {
        /** disabled in screenshot tests to keep the composition idle */ @Volatile var ticking = true
        @Volatile var askOnStart = true
        const val EXTRA_ADHKAR_TAB = "adhkar_tab"
        const val EXTRA_OCCASIONS = "occasions"
    }
}

@Composable
private fun CityRoute(current: com.midroid.prayertimes.domain.Place, onDone: () -> Unit, pick: (com.midroid.prayertimes.domain.Place) -> Unit, manualActive: Boolean = false, onManual: () -> Unit = {}) {
    val ctx = LocalContext.current
    var status by remember { mutableStateOf<String?>(null) }
    val locating = stringResource(R.string.locating); val failed = stringResource(R.string.location_failed); val denied = stringResource(R.string.location_denied)
    fun locate() {
        status = locating
        Locator.request(ctx) { loc ->
            if (loc == null) status = failed else { pick(Locator.toPlace(loc.latitude, loc.longitude)); onDone() }
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) locate() else status = denied }
    CityScreen(current, status, onPick = { pick(it); onDone() }, onBack = onDone, manualActive = manualActive, onManual = onManual, onLocate = {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) locate()
        else launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    })
}
