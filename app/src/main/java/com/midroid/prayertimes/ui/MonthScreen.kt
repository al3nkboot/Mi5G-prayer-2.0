package com.midroid.prayertimes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.midroid.prayertimes.R
import com.midroid.prayertimes.data.AppSettings
import com.midroid.prayertimes.domain.Hijri
import com.midroid.prayertimes.domain.MonthSchedule
import com.midroid.prayertimes.domain.Prayer
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthScreen(s: AppSettings, onBack: () -> Unit) {
    val ar = isArabic()
    var month by remember(s.place) { mutableStateOf(YearMonth.now(s.place.zoneId)) }
    val today = remember { LocalDate.now(s.place.zoneId) }
    val rows = remember(s.place, month, s.calc, s.hijriAdjust) {
        MonthSchedule.rows(s.place, month, s.calc, s.hijriAdjust)
    }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var sharing by remember { mutableStateOf(false) }
    val loc = if (ar) Locale("ar") else Locale.ENGLISH
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = {
        TopAppBar(title = { Text(stringResource(R.string.monthly_title)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            actions = {
                IconButton(
                    enabled = !sharing,
                    modifier = Modifier.testTag("monthly_share"),
                    onClick = {
                        sharing = true
                        scope.launch {
                            runCatching {
                                val prayerNames = Prayer.entries.map { p ->
                                    ctx.getString(
                                        when (p) {
                                            Prayer.FAJR -> R.string.fajr; Prayer.SUNRISE -> R.string.sunrise
                                            Prayer.DHUHR -> R.string.dhuhr; Prayer.ASR -> R.string.asr
                                            Prayer.MAGHRIB -> R.string.maghrib; Prayer.ISHA -> R.string.isha
                                        }
                                    )
                                }
                                val bmp = withContext(Dispatchers.Default) {
                                    MonthShare.render(rows, month, s.place, ar, { prayerNames[it.ordinal] },
                                        ctx.getString(R.string.col_date), ctx.getString(R.string.col_hijri))
                                }
                                val uri = withContext(Dispatchers.IO) {
                                    MonthShare.writeAndUri(ctx, bmp, "monthly-${month}.png")
                                }
                                ctx.startActivity(android.content.Intent.createChooser(MonthShare.shareIntent(uri), ctx.getString(R.string.monthly_share)))
                            }
                            sharing = false
                        }
                    }) { Icon(Icons.Filled.Share, stringResource(R.string.monthly_share)) }
            })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Row(Modifier.fillMaxWidth().padding(Oasis.gapSm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { month = month.minusMonths(1) }, modifier = Modifier.testTag("monthly_prev")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                }
                Text("${month.month.getDisplayName(TextStyle.FULL, loc)} ${month.year}",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("monthly_label"))
                IconButton(onClick = { month = month.plusMonths(1) }, modifier = Modifier.testTag("monthly_next")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
                }
            }
            val hScroll = rememberScrollState()
            Column(Modifier.fillMaxSize().horizontalScroll(hScroll).verticalScroll(rememberScrollState()).padding(horizontal = Oasis.gapSm)) {
                // header
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    HeaderCell(stringResource(R.string.col_date))
                    HeaderCell(stringResource(R.string.col_hijri))
                    Prayer.entries.forEach { HeaderCell(prayerName(it)) }
                }
                rows.forEach { r ->
                    val isToday = r.date == today && YearMonth.from(r.date) == month
                    Row(Modifier.fillMaxWidth()
                        .background(if (isToday) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            MaterialTheme.shapes.small)
                        .padding(vertical = 6.dp)
                        .testTag(if (isToday) "monthly_today" else "monthly_row_${r.date}"),
                        verticalAlignment = Alignment.CenterVertically) {
                        BodyCell("${r.date.dayOfMonth}/${r.date.monthValue}", bold = isToday)
                        BodyCell(Hijri.format(r.hijri, ar), bold = isToday)
                        Prayer.entries.forEach { p -> BodyCell(formatTime(r.times.getValue(p), ar), bold = isToday) }
                    }
                    Spacer(Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(t: String) {
    Text(t, Modifier.widthIn(min = 86.dp).width(110.dp).padding(horizontal = 4.dp),
        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
}

@Composable
private fun BodyCell(t: String, bold: Boolean) {
    Text(t, Modifier.widthIn(min = 86.dp).width(110.dp).padding(horizontal = 4.dp),
        style = MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
}
