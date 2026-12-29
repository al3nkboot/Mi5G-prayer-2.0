package com.midroid.prayertimes.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.prayertimes.PrayerApp
import com.midroid.prayertimes.R
import com.midroid.prayertimes.data.AppSettings
import com.midroid.prayertimes.domain.Khatma
import java.time.ZonedDateTime

/**
 * خطة ختمة خفيفة: ورد يومي بالصفحات يختاره المستخدم، زر واحد لتسجيل إتمام ورد اليوم،
 * وتقدم وتاريخ إتمام متوقع. لا مصحف مدمج — التطبيق يتتبع الأرقام فقط.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhatmaScreen(s: AppSettings, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val store = remember { (ctx.applicationContext as PrayerApp).khatma }
    val state by store.state.collectAsStateWithLifecycle()
    val ar = isArabic()
    val today = remember(s.place) { ZonedDateTime.now(PrayerApp.clock).withZoneSameInstant(s.place.zoneId).toLocalDate() }
    val done = Khatma.isDone(state.readPages)
    val loggedToday = state.lastReadEpochDay == today.toEpochDay()
    val finish = remember(state, today) { Khatma.expectedFinish(state.readPages, state.dailyPages, today) }
    var confirmReset by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    Scaffold(containerColor = c.background, topBar = {
        TopAppBar(title = { Text(stringResource(R.string.khatma_title)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = c.background),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(c.background).verticalScroll(rememberScrollState()).padding(horizontal = Oasis.gapLg, vertical = Oasis.gapMd)) {
            Text(stringResource(R.string.khatma_note), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            Spacer(Modifier.height(Oasis.gapMd))
            Card(Modifier.fillMaxWidth(), shape = Oasis.shapeMd,
                colors = CardDefaults.cardColors(containerColor = c.surface),
                border = BorderStroke(1.dp, c.outlineVariant)) {
                Column(Modifier.padding(Oasis.gapLg), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${Khatma.progressPercent(state.readPages)}٪", style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold, color = c.primary, modifier = Modifier.testTag("khatma_percent"))
                    Spacer(Modifier.height(Oasis.gapSm))
                    LinearProgressIndicator(progress = { state.readPages.toFloat() / Khatma.TOTAL_PAGES },
                        modifier = Modifier.fillMaxWidth().testTag("khatma_progress"))
                    Spacer(Modifier.height(Oasis.gapSm))
                    Text(stringResource(R.string.khatma_progress, state.readPages, Khatma.TOTAL_PAGES),
                        style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.khatma_remaining, Khatma.remainingPages(state.readPages)),
                        style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                    if (done) {
                        Spacer(Modifier.height(Oasis.gapSm))
                        Text(stringResource(R.string.khatma_done_title), style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, color = c.primary, textAlign = TextAlign.Center)
                    } else if (finish != null) {
                        Spacer(Modifier.height(Oasis.gapSm))
                        Text(stringResource(R.string.khatma_finish_expected, formatGregorian(finish, ar)),
                            style = MaterialTheme.typography.bodyMedium, color = c.secondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(Oasis.gapMd))
            Card(Modifier.fillMaxWidth(), shape = Oasis.shapeMd,
                colors = CardDefaults.cardColors(containerColor = c.surface),
                border = BorderStroke(1.dp, c.outlineVariant)) {
                Column(Modifier.padding(Oasis.gapLg)) {
                    StepperRow(stringResource(R.string.khatma_daily), "${state.dailyPages}",
                        "khatma_daily_minus", "khatma_daily_plus", "khatma_daily",
                        onMinus = { store.setDaily(state.dailyPages - 1) },
                        onPlus = { store.setDaily(state.dailyPages + 1) })
                    StepperRow(stringResource(R.string.khatma_correct), "${state.readPages}",
                        "khatma_read_minus", "khatma_read_plus", "khatma_read",
                        onMinus = { store.setRead(state.readPages - state.dailyPages) },
                        onPlus = { store.setRead(state.readPages + state.dailyPages) })
                }
            }
            Spacer(Modifier.height(Oasis.gapLg))
            Button(onClick = { store.logToday(today) }, enabled = !done && !loggedToday,
                modifier = Modifier.fillMaxWidth().testTag("khatma_log_btn")) {
                Text(stringResource(if (loggedToday) R.string.khatma_logged_today else R.string.khatma_log_today))
            }
            if (state.readPages > 0 || state.startedEpochDay >= 0) {
                TextButton(onClick = { if (confirmReset) { store.reset(); confirmReset = false } else confirmReset = true },
                    modifier = Modifier.fillMaxWidth().testTag("khatma_reset")) {
                    Text(stringResource(if (confirmReset) R.string.khatma_reset_confirm else R.string.khatma_reset))
                }
            }
            Spacer(Modifier.height(Oasis.gapLg))
        }
    }
}

@Composable
private fun StepperRow(label: String, value: String, minusTag: String, plusTag: String, valueTag: String,
                       onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = Oasis.gapXs), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = onMinus, modifier = Modifier.testTag(minusTag)) { Icon(Icons.Filled.KeyboardArrowDown, null) }
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag(valueTag))
        IconButton(onClick = onPlus, modifier = Modifier.testTag(plusTag)) { Icon(Icons.Filled.Add, null) }
    }
}
