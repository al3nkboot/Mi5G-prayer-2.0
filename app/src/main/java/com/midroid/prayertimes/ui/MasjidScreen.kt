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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.midroid.prayertimes.R
import com.midroid.prayertimes.data.AppSettings
import com.midroid.prayertimes.domain.Iqama
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerLog
import com.midroid.prayertimes.domain.PrayerEngine
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * «مسجدي»: فارق الإقامة عن الأذان لكل صلاة في مسجد المستخدم المعتاد، مع أوقات إقامة اليوم
 * المحسوبة، ووقت خطبة الجمعة (عرض فقط)، وتنبيه قبل الإقامة بمدة يختارها.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasjidScreen(s: AppSettings, update: ((AppSettings) -> AppSettings) -> Unit, onBack: () -> Unit) {
    val ar = isArabic()
    val today = remember(s.place) { LocalDate.now(s.place.zoneId) }
    val day = remember(s.place, today, s.calc) { PrayerEngine.day(s.place, today, s.calc) }
    val c = MaterialTheme.colorScheme
    Scaffold(containerColor = c.background, topBar = {
        TopAppBar(title = { Text(stringResource(R.string.masjid_title)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = c.background),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(c.background).verticalScroll(rememberScrollState()).padding(horizontal = Oasis.gapLg, vertical = Oasis.gapMd)) {
            Text(stringResource(R.string.masjid_note), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            Spacer(Modifier.height(Oasis.gapMd))
            Card(Modifier.fillMaxWidth(), shape = Oasis.shapeMd,
                colors = CardDefaults.cardColors(containerColor = c.surface),
                border = BorderStroke(1.dp, c.outlineVariant)) {
                Column(Modifier.padding(Oasis.gapLg)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.masjid_enable), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = s.iqamaOn, onCheckedChange = { v -> update { it.copy(iqamaOn = v) } },
                            modifier = Modifier.testTag("masjid_on"))
                    }
                    if (s.iqamaOn) {
                        Spacer(Modifier.height(Oasis.gapSm))
                        PrayerLog.PRAYERS.forEach { p ->
                            IqamaRow(p, today, day[p], s.iqamaOffsets[p.ordinal], ar) { newOff ->
                                update { st -> st.copy(iqamaOffsets = st.iqamaOffsets.toMutableList().also { it[p.ordinal] = newOff }) }
                            }
                        }
                        Spacer(Modifier.height(Oasis.gapSm))
                        MinutesStepper(stringResource(R.string.iqama_remind_label), s.iqamaRemindMin, Iqama.REMIND_STEPS,
                            "iqama_remind", ar) { v -> update { it.copy(iqamaRemindMin = v) } }
                        Text(stringResource(R.string.iqama_remind_note), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(Oasis.gapMd))
            Card(Modifier.fillMaxWidth(), shape = Oasis.shapeMd,
                colors = CardDefaults.cardColors(containerColor = c.surface),
                border = BorderStroke(1.dp, c.outlineVariant)) {
                Column(Modifier.padding(Oasis.gapLg)) {
                    Text(stringResource(R.string.khutbah_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(Oasis.gapXs))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.khutbah_label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = { update { it.copy(khutbahMin = (it.khutbahMin - 5).coerceAtLeast(10 * 60)) } },
                            modifier = Modifier.testTag("khutbah_minus")) { Icon(Icons.Filled.KeyboardArrowDown, null) }
                        Text(formatClock(s.khutbahMin, ar), style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, modifier = Modifier.testTag("khutbah_value"))
                        IconButton(onClick = { update { it.copy(khutbahMin = (it.khutbahMin + 5).coerceAtMost(15 * 60)) } },
                            modifier = Modifier.testTag("khutbah_plus")) { Icon(Icons.Filled.Add, null) }
                    }
                    Text(stringResource(R.string.khutbah_note), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(Oasis.gapLg))
        }
    }
}

@Composable
private fun IqamaRow(p: Prayer, date: LocalDate, adhan: ZonedDateTime, offset: Int, ar: Boolean, onOffset: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(vertical = Oasis.gapXs)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(prayerName(p, date), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(formatTime(adhan, ar), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            if (offset > 0) {
                Text(" ← ", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                Text(formatTime(Iqama.iqamaTime(adhan, offset), ar), style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold, color = c.primary, modifier = Modifier.testTag("iqama_time_${p.name}"))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.iqama_offset_label), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, modifier = Modifier.weight(1f))
            IconButton(onClick = { onOffset(stepIn(Iqama.OFFSET_STEPS, offset, -1)) },
                modifier = Modifier.testTag("iqama_minus_${p.name}")) { Icon(Icons.Filled.KeyboardArrowDown, null) }
            Text(if (offset == 0) stringResource(R.string.iqama_none) else stringResource(R.string.minutes_fmt, offset),
                style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("iqama_offset_${p.name}"))
            IconButton(onClick = { onOffset(stepIn(Iqama.OFFSET_STEPS, offset, +1)) },
                modifier = Modifier.testTag("iqama_plus_${p.name}")) { Icon(Icons.Filled.Add, null) }
        }
    }
}

@Composable
private fun MinutesStepper(label: String, value: Int, steps: List<Int>, tagPrefix: String, ar: Boolean, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange(stepIn(steps, value, -1)) }, modifier = Modifier.testTag("${tagPrefix}_minus")) {
            Icon(Icons.Filled.KeyboardArrowDown, null)
        }
        Text(if (value == 0) stringResource(R.string.iqama_at_time) else stringResource(R.string.minutes_fmt, value),
            style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag("${tagPrefix}_value"))
        IconButton(onClick = { onChange(stepIn(steps, value, +1)) }, modifier = Modifier.testTag("${tagPrefix}_plus")) {
            Icon(Icons.Filled.Add, null)
        }
    }
}

private fun stepIn(steps: List<Int>, value: Int, dir: Int): Int {
    val i = steps.indexOf(value).let { if (it < 0) 0 else it }
    return steps[(i + dir).coerceIn(0, steps.size - 1)]
}

/** Minutes since midnight as a localized clock string. */
private fun formatClock(minutes: Int, ar: Boolean): String =
    formatTime(ZonedDateTime.of(LocalDate.now(), LocalTime.of(minutes / 60, minutes % 60), java.time.ZoneId.systemDefault()), ar)
