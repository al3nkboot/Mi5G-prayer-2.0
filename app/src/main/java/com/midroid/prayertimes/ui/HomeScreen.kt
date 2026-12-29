package com.midroid.prayertimes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.midroid.prayertimes.R
import com.midroid.prayertimes.data.AppSettings
import com.midroid.prayertimes.domain.DayPhase
import com.midroid.prayertimes.domain.Hijri
import com.midroid.prayertimes.domain.Night
import com.midroid.prayertimes.domain.NowState
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.domain.PrayerEngine
import com.midroid.prayertimes.domain.Routine
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class Perms(val notifications: Boolean, val exact: Boolean, val dnd: Boolean = true)

/**
 * الشاشة الرئيسية بهوية «الواحة الذهبية»: بطاقة البطل أولًا، ثم قائمة المواقيت مباشرة،
 * ثم منتصف الليل والثلث الأخير، ثم بطاقتا الورد والمناسبة، ثم الأدوات في شبكة أيقونات.
 * كل الأشكال والمسافات من Oasis في Theme.kt وكل الخط من Noto Sans Arabic.
 */
@Composable
fun HomeScreen(
    s: AppSettings,
    now: ZonedDateTime,
    perms: Perms,
    onCity: () -> Unit,
    onSettings: () -> Unit,
    onExact: () -> Unit,
    onGrantNotif: () -> Unit,
    onQibla: () -> Unit = {},
    onAdhkar: () -> Unit = {},
    onTasbih: () -> Unit = {},
    onZakat: () -> Unit = {},
    onMonthly: () -> Unit = {},
    onOccasions: () -> Unit = {},
    onLog: () -> Unit = {},
    onKhatma: () -> Unit = {},
    onMasjid: () -> Unit = {},
) {
    val st = remember(s, now.withSecond(0).withNano(0)) { PrayerEngine.now(s.place, now, s.calc) }
    val night = remember(s, now.withSecond(0).withNano(0)) { Night.around(s.place, now, s.calc) }
    val remaining = Duration.between(now, st.nextAt)
    val ar = isArabic()
    val local = now.withZoneSameInstant(s.place.zoneId)
    val phase = Routine.phase(local, st.day[Prayer.FAJR], st.day[Prayer.SUNRISE], st.day[Prayer.DHUHR], st.day[Prayer.ASR], st.day[Prayer.MAGHRIB], night.lastThird, night.fajr)
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(c.background).systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = Oasis.gapLg)) {
        Row(Modifier.fillMaxWidth().padding(vertical = Oasis.gapSm), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clip(Oasis.shapeSm).clickable(onClick = onCity).padding(Oasis.gapSm).testTag("city"), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, null, tint = c.primary)
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(placeName(s.place), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (countryName(s.place).isNotEmpty()) Text(countryName(s.place), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
            }
            IconButton(onClick = onQibla, modifier = Modifier.testTag("qibla")) { Icon(painterResource(R.drawable.ic_qibla), stringResource(R.string.qibla)) }
            IconButton(onClick = onSettings, modifier = Modifier.testTag("settings")) { Icon(Icons.Filled.Settings, stringResource(R.string.settings)) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = Oasis.gapXs), horizontalArrangement = Arrangement.spacedBy(Oasis.gapSm)) {
            Text(formatGregorian(local.toLocalDate(), ar), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(Hijri.format(Hijri.at(s.place, now, s.calc, s.hijriAdjust), ar), style = MaterialTheme.typography.bodyMedium, color = c.primary, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(Oasis.gapSm))
        val anyAlert = s.alerts.any { it != com.midroid.prayertimes.domain.AlertMode.OFF }
        if (anyAlert && !perms.notifications) { NoticeCard(stringResource(R.string.notif_perm_off), stringResource(R.string.grant), onGrantNotif); Spacer(Modifier.height(Oasis.gapSm)) }
        else if (anyAlert && !perms.exact) { NoticeCard(stringResource(R.string.exact_off), stringResource(R.string.fix), onExact, Modifier.testTag("exact_note")); Spacer(Modifier.height(Oasis.gapSm)) }

        HeroCard(st, remaining, local)
        Spacer(Modifier.height(Oasis.gapMd))

        val ramadan = remember(s, now.withSecond(0).withNano(0)) {
            com.midroid.prayertimes.domain.Ramadan.state(s.place, now, s.calc, s.hijriAdjust, s.ramadanOn, s.imsakOffsetMin)
        }
        if (ramadan.active) {
            RamadanCard(ramadan, now, ar)
            Spacer(Modifier.height(Oasis.gapMd))
        }

        Prayer.entries.forEach { p -> PrayerRow(p, st, ar) }

        Spacer(Modifier.height(Oasis.gapSm))
        NightRow(stringResource(R.string.midnight), formatTime(night.midnight, ar), stringResource(R.string.last_third), formatTime(night.lastThird, ar))
        Spacer(Modifier.height(Oasis.gapMd))

        RoutineCard(phase)
        Spacer(Modifier.height(Oasis.gapMd))
        NextOccasionCard(s, local.toLocalDate(), ar, onOccasions)

        Spacer(Modifier.height(Oasis.gapLg))
        Text(stringResource(R.string.tools), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(Oasis.gapSm))
        val tools = listOf(
            Tool(painterResource(R.drawable.ic_qibla), stringResource(R.string.qibla), "tool_qibla", onQibla),
            Tool(painterResource(R.drawable.ic_tool_adhkar), stringResource(R.string.tool_adhkar), "adhkar", onAdhkar),
            Tool(painterResource(R.drawable.ic_tool_tasbih), stringResource(R.string.tasbih), "tasbih", onTasbih),
            Tool(painterResource(R.drawable.ic_tool_zakat), stringResource(R.string.zakat), "zakat", onZakat),
            Tool(painterResource(R.drawable.ic_tool_monthly), stringResource(R.string.monthly_title), "monthly", onMonthly),
            Tool(painterResource(R.drawable.ic_tool_occasions), stringResource(R.string.occasions_title), "occasions", onOccasions),
            Tool(painterResource(R.drawable.ic_tool_log), stringResource(R.string.log_title), "log", onLog),
            Tool(painterResource(R.drawable.ic_tool_khatma), stringResource(R.string.khatma_title), "khatma", onKhatma),
            Tool(painterResource(R.drawable.ic_tool_masjid), stringResource(R.string.masjid_title), "masjid", onMasjid),
        )
        // عمودان عند تكبير الخط 150% فأكثر حتى لا ينقص أي اسم أداة
        val cols = if (LocalDensity.current.fontScale >= 1.5f) 2 else 3
        tools.chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Oasis.gapSm)) {
                row.forEach { t -> ToolTile(t.icon, t.label, t.tag, t.onClick, Modifier.weight(1f)) }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(Oasis.gapSm))
        }

        Spacer(Modifier.height(Oasis.gapXs))
        Text(methodName(s.calc.method), style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(Oasis.gapLg))
    }
}

private class Tool(val icon: Painter, val label: String, val tag: String, val onClick: () -> Unit)

@Composable
private fun HeroCard(st: NowState, remaining: Duration, local: ZonedDateTime) {
    val nextName = prayerName(st.next, st.nextAt.toLocalDate())
    val shape = Oasis.shapeLg
    Box(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(prayerCover(st.next))).border(1.dp, Color.White.copy(alpha = .14f), shape).padding(Oasis.gapXl - 4.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.after_named, nextName), color = Color.White.copy(alpha = .88f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(PrayerEngine.formatCountdown(remaining), color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.SemiBold,
                lineHeight = 60.sp, style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr), modifier = Modifier.testTag("countdown"))
            Text(formatTime(st.nextAt, isArabic()), color = GoldSoft, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(Oasis.gapMd))
            SunArc(st, local, Modifier.fillMaxWidth().height(70.dp))
        }
    }
}

@Composable
private fun NightRow(l1: String, t1: String, l2: String, t2: String) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(Oasis.shapeSm).background(c.surface).border(1.dp, c.outlineVariant, Oasis.shapeSm).padding(horizontal = Oasis.gapLg, vertical = Oasis.gapSm).testTag("night_row"),
        verticalAlignment = Alignment.CenterVertically) {
        Text(l1, style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant, modifier = Modifier.testTag("midnight"))
        Spacer(Modifier.width(6.dp))
        Text(t1, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Text(l2, style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant, modifier = Modifier.testTag("last_third"))
        Spacer(Modifier.width(6.dp))
        Text(t2, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun RoutineCard(phase: DayPhase) {
    val text = stringResource(when (phase) {
        DayPhase.LAST_THIRD -> R.string.routine_last_third
        DayPhase.MORNING_ADHKAR -> R.string.routine_morning
        DayPhase.FORENOON -> R.string.routine_forenoon
        DayPhase.AFTERNOON -> R.string.routine_afternoon
        DayPhase.EVENING_ADHKAR -> R.string.routine_evening
        DayPhase.NIGHT -> R.string.routine_night
    })
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(Oasis.shapeMd).background(c.surface).border(1.dp, c.outlineVariant, Oasis.shapeMd).padding(Oasis.gapLg).testTag("routine")) {
        Text(stringResource(R.string.routine_title), style = MaterialTheme.typography.labelLarge, color = c.primary, fontWeight = FontWeight.SemiBold)
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = Oasis.gapXs))
    }
}

@Composable
private fun ToolTile(icon: Painter, label: String, tag: String, onClick: () -> Unit, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Column(modifier.clip(Oasis.shapeMd).background(c.surface).border(1.dp, c.outlineVariant, Oasis.shapeMd).clickable(onClick = onClick).testTag(tag).padding(vertical = Oasis.gapMd, horizontal = Oasis.gapXs),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.onPrimaryContainer, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(Oasis.gapSm))
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** Original day-arc: sun travels from sunrise to maghrib; dashed night arc otherwise. */
@Composable
private fun SunArc(st: NowState, local: ZonedDateTime, modifier: Modifier) {
    val rise = st.day[Prayer.SUNRISE].toEpochSecond(); val set = st.day[Prayer.MAGHRIB].toEpochSecond()
    val t = local.toEpochSecond()
    val frac = ((t - rise).toFloat() / (set - rise)).coerceIn(0f, 1f)
    val isDay = t in rise..set
    Canvas(modifier) {
        val w = size.width; val h = size.height * 2
        val r = Size(w * .9f, h * .9f); val tl = Offset(w * .05f, size.height * .1f)
        drawLine(Color.White.copy(alpha = .25f), Offset(0f, size.height * .1f + r.height / 2), Offset(w, size.height * .1f + r.height / 2), 2f)
        drawArc(Color.White.copy(alpha = .35f), 180f, 180f, false, tl, r, style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))
        if (isDay) drawArc(GoldSoft, 180f, 180f * frac, false, tl, r, style = Stroke(5f, cap = StrokeCap.Round))
        val ang = PI + PI * frac
        val cx = tl.x + r.width / 2 + (r.width / 2) * cos(ang).toFloat(); val cy = tl.y + r.height / 2 + (r.height / 2) * sin(ang).toFloat()
        drawCircle(if (isDay) GoldSoft else Color.White.copy(alpha = .6f), 11f, Offset(cx, cy))
        if (isDay) drawCircle(GoldSoft.copy(alpha = .3f), 22f, Offset(cx, cy))
    }
}

/** صف صلاة: الحالية بحاوية لونية، والقادمة بإطار وشارة موحّدة. */
@Composable
private fun PrayerRow(p: Prayer, st: NowState, ar: Boolean) {
    val isCurrent = st.current == p && p != Prayer.SUNRISE
    val isNext = st.next == p && st.nextAt.toLocalDate() == st.day.date
    val c = MaterialTheme.colorScheme
    val container = if (isCurrent) c.primaryContainer else c.surface
    var m = Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(Oasis.shapeMd).background(container)
    if (isNext) m = m.border(1.5.dp, c.primary, Oasis.shapeMd)
    val content = if (isCurrent) c.onPrimaryContainer else c.onSurface
    Row(m.padding(horizontal = Oasis.gapLg, vertical = Oasis.gapMd).testTag("row_${p.name}"), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(if (isCurrent) c.primary else if (isNext) c.secondary else c.outline))
        Spacer(Modifier.width(Oasis.gapMd))
        Text(prayerName(p, st.day.date), style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isCurrent || isNext) FontWeight.Bold else FontWeight.Normal,
            color = if (p == Prayer.SUNRISE) c.onSurfaceVariant else content)
        if (isCurrent || isNext) {
            Spacer(Modifier.width(Oasis.gapSm))
            Text(stringResource(if (isCurrent) R.string.now_label else R.string.next_label),
                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                color = if (isCurrent) c.onPrimary else c.onSecondaryContainer,
                modifier = Modifier.clip(Oasis.pill).background(if (isCurrent) c.primary else c.secondaryContainer).padding(horizontal = 10.dp, vertical = 3.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(formatTime(st.day[p], ar), style = MaterialTheme.typography.titleMedium, fontWeight = if (isCurrent || isNext) FontWeight.Bold else FontWeight.Medium, color = content)
    }
}

@Composable
private fun RamadanCard(r: com.midroid.prayertimes.domain.RamadanState, now: ZonedDateTime, ar: Boolean) {
    val c = MaterialTheme.colorScheme
    val targetLabel = stringResource(
        if (r.targetKind == com.midroid.prayertimes.domain.RamadanTarget.IFTAR) R.string.until_iftar else R.string.until_imsak)
    Column(Modifier.fillMaxWidth().clip(Oasis.shapeMd).background(c.tertiaryContainer).border(1.dp, c.outlineVariant, Oasis.shapeMd).padding(Oasis.gapLg).testTag("ramadan"),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.ramadan_title), style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold, color = c.onTertiaryContainer)
        Spacer(Modifier.height(Oasis.gapSm))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.suhoor), style = MaterialTheme.typography.labelLarge, color = c.onTertiaryContainer)
                Text(formatTime(r.imsak, ar), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.onTertiaryContainer)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.iftar), style = MaterialTheme.typography.labelLarge, color = c.onTertiaryContainer)
                Text(formatTime(r.iftar, ar), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.onTertiaryContainer)
            }
        }
        Spacer(Modifier.height(Oasis.gapSm))
        val remaining = Duration.between(now, r.targetAt)
        Text("$targetLabel  ${PrayerEngine.formatCountdown(remaining)}",
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.onTertiaryContainer,
            modifier = Modifier.testTag("ramadan_countdown"))
    }
}

/** Next Hijri occasion with its countdown; tapping opens the occasions calendar. */
@Composable
private fun NextOccasionCard(s: AppSettings, today: java.time.LocalDate, ar: Boolean, onClick: () -> Unit) {
    val o = remember(today, s.hijriAdjust) { com.midroid.prayertimes.domain.Occasions.next(today, s.hijriAdjust) }
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(Oasis.shapeMd).background(c.surface).border(1.dp, c.outlineVariant, Oasis.shapeMd).clickable(onClick = onClick).padding(Oasis.gapLg).testTag("next_occasion"),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.occasion_next), style = MaterialTheme.typography.labelLarge, color = c.primary, fontWeight = FontWeight.SemiBold)
            Text(stringResource(occasionNameRes(o.id)), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp))
            Text(Hijri.format(Hijri.of(o.start, s.hijriAdjust), ar) + " · " + formatGregorian(o.start, ar),
                style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        Text(occasionCountdown(o, today), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
            color = c.onSecondaryContainer,
            modifier = Modifier.clip(Oasis.pill).background(c.secondaryContainer).padding(horizontal = 10.dp, vertical = 3.dp).testTag("next_occasion_countdown"))
    }
}
