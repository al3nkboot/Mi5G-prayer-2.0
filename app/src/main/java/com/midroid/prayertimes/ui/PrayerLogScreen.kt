package com.midroid.prayertimes.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerLog
import com.midroid.prayertimes.domain.PrayerMark
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * سجل الصلاة وعدّادات القضاء: تسجيل هادئ لآخر سبعة أيام، سلسلة الأيام المكتملة،
 * وعدّاد قضاء متبقٍّ يُخفَّض تلقائيًا عند تسجيل صلاة قضاءً. أيام العذر لا تكسر السلسلة.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerLogScreen(s: AppSettings, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val store = remember { (ctx.applicationContext as PrayerApp).prayerLog }
    val state by store.state.collectAsStateWithLifecycle()
    val ar = isArabic()
    val today = remember(s.place) { ZonedDateTime.now(PrayerApp.clock).withZoneSameInstant(s.place.zoneId).toLocalDate() }
    val streak = remember(state, today) { PrayerLog.streak(state.marks, state.excused, today) }
    val c = MaterialTheme.colorScheme
    Scaffold(containerColor = c.background, topBar = {
        TopAppBar(title = { Text(stringResource(R.string.log_title)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = c.background),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(c.background).verticalScroll(rememberScrollState()).padding(horizontal = Oasis.gapLg, vertical = Oasis.gapMd)) {
            Text(stringResource(R.string.log_note), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            Spacer(Modifier.height(Oasis.gapMd))
            Card(Modifier.fillMaxWidth(), shape = Oasis.shapeMd,
                colors = CardDefaults.cardColors(containerColor = c.surface),
                border = BorderStroke(1.dp, c.outlineVariant)) {
                Row(Modifier.padding(Oasis.gapLg), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$streak", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                            color = c.primary, modifier = Modifier.testTag("log_streak"))
                        Text(stringResource(R.string.log_streak_label), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { store.setDebt(state.qadaDebt - 1) }, modifier = Modifier.testTag("qada_minus")) {
                                Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.log_qada_minus))
                            }
                            Text("${state.qadaDebt}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                                color = c.primary, modifier = Modifier.testTag("qada_debt"))
                            IconButton(onClick = { store.setDebt(state.qadaDebt + 1) }, modifier = Modifier.testTag("qada_plus")) {
                                Icon(Icons.Filled.Add, stringResource(R.string.log_qada_plus))
                            }
                        }
                        Text(stringResource(R.string.log_qada_label), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
            }
            Spacer(Modifier.height(Oasis.gapMd))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Oasis.gapLg)) {
                LegendDot(c.primary, stringResource(R.string.log_legend_ontime))
                LegendDot(c.secondary, stringResource(R.string.log_legend_qada))
                LegendDot(c.outlineVariant, stringResource(R.string.log_legend_none))
            }
            Spacer(Modifier.height(Oasis.gapMd))
            for (back in 0..6) {
                val date = today.minusDays(back.toLong())
                DayCard(date, back, ar, state.marks[date].orEmpty(), date in state.excused,
                    onCycle = { p -> store.cycle(date, p) },
                    onExcuse = { v -> store.setExcused(date, v) })
                Spacer(Modifier.height(Oasis.gapSm))
            }
            Spacer(Modifier.height(Oasis.gapLg))
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.size(Oasis.gapXs))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayCard(date: LocalDate, daysBack: Int, ar: Boolean,
                    marks: Map<Prayer, PrayerMark>, excused: Boolean,
                    onCycle: (Prayer) -> Unit, onExcuse: (Boolean) -> Unit) {
    val c = MaterialTheme.colorScheme
    val locale = if (ar) Locale("ar") else Locale.ENGLISH
    val title = when (daysBack) {
        0 -> stringResource(R.string.log_today)
        1 -> stringResource(R.string.log_yesterday)
        else -> date.format(DateTimeFormatter.ofPattern("EEEE", locale))
    }
    Card(Modifier.fillMaxWidth().testTag("log_day_${date.toEpochDay()}"), shape = Oasis.shapeMd,
        colors = CardDefaults.cardColors(containerColor = c.surface),
        border = BorderStroke(1.dp, c.outlineVariant)) {
        Column(Modifier.padding(Oasis.gapLg)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(formatGregorian(date, ar), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
                Text(stringResource(R.string.log_excuse), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                Spacer(Modifier.size(Oasis.gapSm))
                Switch(checked = excused, onCheckedChange = onExcuse, modifier = Modifier.testTag("log_excuse_${date.toEpochDay()}"))
            }
            Spacer(Modifier.height(Oasis.gapMd))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Oasis.gapSm)) {
                PrayerLog.PRAYERS.forEach { p ->
                    MarkChip(p, date, marks[p] ?: PrayerMark.NONE, Modifier.weight(1f)) { onCycle(p) }
                }
            }
        }
    }
}

@Composable
private fun MarkChip(p: Prayer, date: LocalDate, mark: PrayerMark, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val (bg, fg) = when (mark) {
        PrayerMark.ON_TIME -> c.primary to c.onPrimary
        PrayerMark.QADA -> c.secondaryContainer to c.onSecondaryContainer
        PrayerMark.NONE -> c.surface to c.onSurfaceVariant
    }
    Column(modifier.clip(Oasis.pill)
        .background(bg)
        .then(if (mark == PrayerMark.NONE) Modifier.border(1.dp, c.outlineVariant, Oasis.pill) else Modifier)
        .clickable(onClick = onClick)
        .testTag("log_${date.toEpochDay()}_${p.name}")
        .padding(horizontal = Oasis.gapXs, vertical = Oasis.gapSm),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(prayerName(p, date), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = fg, textAlign = TextAlign.Center)
        Text(stringResource(when (mark) {
            PrayerMark.ON_TIME -> R.string.log_legend_ontime
            PrayerMark.QADA -> R.string.log_legend_qada
            PrayerMark.NONE -> R.string.log_legend_none
        }), style = MaterialTheme.typography.labelSmall, color = fg, textAlign = TextAlign.Center)
    }
}
