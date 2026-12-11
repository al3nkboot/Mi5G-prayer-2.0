package com.midroid.prayertimes.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.midroid.prayertimes.R
import com.midroid.prayertimes.data.AppSettings
import com.midroid.prayertimes.domain.Hijri
import com.midroid.prayertimes.domain.Occasion
import com.midroid.prayertimes.domain.Occasions
import java.time.LocalDate

/** Hijri occasions & sunnah calendar: the next occurrence of every occasion, with countdown and reminders. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OccasionsScreen(s: AppSettings, update: ((AppSettings) -> AppSettings) -> Unit, onBack: () -> Unit) {
    val ar = isArabic()
    val today = remember(s.place) { LocalDate.now(s.place.zoneId) }
    val list = remember(today, s.hijriAdjust) { Occasions.upcoming(today, s.hijriAdjust) }
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.occasions_title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.occasions_note), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            list.forEach { o ->
                OccasionCard(o, today, ar, s.hijriAdjust)
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(8.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    ReminderToggle(stringResource(R.string.occasions_remind_eve), s.occasionsOn, "occasions_on") { v ->
                        update { it.copy(occasionsOn = v) }
                    }
                    if (s.occasionsOn) ReminderToggle(stringResource(R.string.occasions_remind_day), s.occasionsDayOn, "occasions_day_on") { v ->
                        update { it.copy(occasionsDayOn = v) }
                    }
                    Text(stringResource(R.string.occasions_remind_note), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ReminderToggle(label: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}

@Composable
private fun OccasionCard(o: Occasion, today: LocalDate, ar: Boolean, hijriAdjust: Int) {
    val c = MaterialTheme.colorScheme
    val ongoing = o.isOngoing(today)
    Card(Modifier.fillMaxWidth().testTag("occasion_${o.id.name}")) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(occasionNameRes(o.id)), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(occasionCountdown(o, today), style = MaterialTheme.typography.labelLarge,
                    color = if (ongoing) c.onPrimary else c.onSecondaryContainer,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(if (ongoing) c.primary else c.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp).testTag("occasion_countdown_${o.id.name}"))
            }
            Spacer(Modifier.height(4.dp))
            val hijriStart = Hijri.format(Hijri.of(o.start, hijriAdjust), ar)
            val hijri = if (o.period) "$hijriStart – ${Hijri.format(Hijri.of(o.end, hijriAdjust), ar)}" else hijriStart
            Text(hijri, style = MaterialTheme.typography.bodyMedium, color = c.secondary, fontWeight = FontWeight.SemiBold)
            val greg = if (o.period) "${formatGregorian(o.start, ar)} – ${formatGregorian(o.end, ar)}"
                else formatGregorian(o.start, ar)
            Text(greg, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(occasionNoteRes(o.id)), style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant, modifier = Modifier.weight(1f))
                if (o.id.fasting) {
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(stringResource(R.string.occasion_fasting_badge), style = MaterialTheme.typography.labelSmall,
                        color = c.onTertiaryContainer,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(c.tertiaryContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp).testTag("occasion_fasting_${o.id.name}"))
                }
            }
        }
    }
}
