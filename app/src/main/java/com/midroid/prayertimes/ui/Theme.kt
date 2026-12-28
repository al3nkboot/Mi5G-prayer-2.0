@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.midroid.prayertimes.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.midroid.prayertimes.R
import com.midroid.prayertimes.domain.Prayer
import com.midroid.prayertimes.data.ThemeMode

// ===== «الواحة الذهبية»: هوية واحدة، لون أساسي واحد #B7791F =====
/** اللون الأساسي الوحيد للتطبيق (فاتح وداكن). يبقى باسم Gold لأن شاشات أخرى تستعمله كلكنة. */
val Gold = Color(0xFFB7791F)
/** ذهبي فاتح للاستعمال على الخلفيات الداكنة والبطاقة البطل فقط. */
val GoldSoft = Color(0xFFE9B949)
/** خلفية رملية دافئة فاتحة وحبر المعيار. */
val Sand = Color(0xFFFAF4E8)
val Ink = Color(0xFF2A2118)

private val Light = lightColorScheme(
    primary = Gold, onPrimary = Color(0xFF1E1404), primaryContainer = Color(0xFFF3E1BF), onPrimaryContainer = Color(0xFF3E2B0A),
    secondary = Color(0xFF8C5A12), onSecondary = Color.White, secondaryContainer = Color(0xFFEFE0C2), onSecondaryContainer = Color(0xFF3A2A10),
    tertiary = Color(0xFF8C5A12), onTertiary = Color.White, tertiaryContainer = Color(0xFFEDE0C6), onTertiaryContainer = Color(0xFF3A2A10),
    background = Sand, onBackground = Ink, surface = Color(0xFFFFFBF2), onSurface = Ink,
    surfaceVariant = Color(0xFFEFE5D2), onSurfaceVariant = Color(0xFF6B5B45), outline = Color(0xFFD8C8AC), outlineVariant = Color(0xFFE7DAC0),
    surfaceContainerLowest = Color(0xFFFFFDF8), surfaceContainerLow = Color(0xFFFCF6EA), surfaceContainer = Color(0xFFF8F1E3),
    surfaceContainerHigh = Color(0xFFF3EBDB), surfaceContainerHighest = Color(0xFFEDE3D1),
)
private val Dark = darkColorScheme(
    primary = Gold, onPrimary = Color(0xFF1E1404), primaryContainer = Color(0xFF4A3410), onPrimaryContainer = Color(0xFFF6E3BE),
    secondary = Color(0xFFDCAF63), onSecondary = Color(0xFF2A1E08), secondaryContainer = Color(0xFF43310F), onSecondaryContainer = Color(0xFFF3E2C0),
    tertiary = Color(0xFFDCAF63), onTertiary = Color(0xFF2A1E08), tertiaryContainer = Color(0xFF3E2E12), onTertiaryContainer = Color(0xFFF3E2C0),
    background = Color(0xFF17120C), onBackground = Color(0xFFF0E6D6), surface = Color(0xFF201910), onSurface = Color(0xFFF0E6D6),
    surfaceVariant = Color(0xFF2E261A), onSurfaceVariant = Color(0xFFC7B79E), outline = Color(0xFF5C4E39), outlineVariant = Color(0xFF3D3324),
    surfaceContainerLowest = Color(0xFF120E08), surfaceContainerLow = Color(0xFF1B150D), surfaceContainer = Color(0xFF201910),
    surfaceContainerHigh = Color(0xFF262016), surfaceContainerHighest = Color(0xFF2C251A),
)

// ===== خط التطبيق: Noto Sans Arabic المتغير لكل العناوين والنصوص والأرقام =====
private fun noto(weight: FontWeight) = Font(
    R.font.noto_sans_arabic, weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)
val NotoArabic = FontFamily(
    noto(FontWeight.Normal), noto(FontWeight.Medium), noto(FontWeight.SemiBold), noto(FontWeight.Bold),
)
private fun TextStyle.n(weight: FontWeight) = copy(fontFamily = NotoArabic, fontWeight = weight)
private val BaseType = Typography()
private val OasisType = Typography(
    displayLarge = BaseType.displayLarge.n(FontWeight.Bold), displayMedium = BaseType.displayMedium.n(FontWeight.Bold), displaySmall = BaseType.displaySmall.n(FontWeight.Bold),
    headlineLarge = BaseType.headlineLarge.n(FontWeight.SemiBold), headlineMedium = BaseType.headlineMedium.n(FontWeight.SemiBold), headlineSmall = BaseType.headlineSmall.n(FontWeight.SemiBold),
    titleLarge = BaseType.titleLarge.n(FontWeight.SemiBold), titleMedium = BaseType.titleMedium.n(FontWeight.Medium), titleSmall = BaseType.titleSmall.n(FontWeight.Medium),
    bodyLarge = BaseType.bodyLarge.n(FontWeight.Normal), bodyMedium = BaseType.bodyMedium.n(FontWeight.Normal), bodySmall = BaseType.bodySmall.n(FontWeight.Normal),
    labelLarge = BaseType.labelLarge.n(FontWeight.Medium), labelMedium = BaseType.labelMedium.n(FontWeight.Medium), labelSmall = BaseType.labelSmall.n(FontWeight.Medium),
)

/** سلم الأشكال والمسافات المعلن الوحيد للشاشة الرئيسية — تُستعمل ثوابته في كل بطاقة وصف وفجوة. */
object Oasis {
    val shapeSm = RoundedCornerShape(12.dp)
    val shapeMd = RoundedCornerShape(16.dp)
    val shapeLg = RoundedCornerShape(24.dp)
    val pill = RoundedCornerShape(percent = 50)
    val gapXs = 4.dp
    val gapSm = 8.dp
    val gapMd = 12.dp
    val gapLg = 16.dp
    val gapXl = 24.dp
}

/** Time-of-day gradient of the hero card, each prayer a tone from the oasis gold palette (not images). */
fun prayerCover(p: Prayer): List<Color> = when (p) {
    Prayer.FAJR -> listOf(Color(0xFF27324F), Color(0xFF5B6A8C))      // فجر بارد
    Prayer.SUNRISE -> listOf(Color(0xFF8A5A2B), Color(0xFFC98B2E))   // شروق
    Prayer.DHUHR -> listOf(Color(0xFF9C6512), Color(0xFFC98B2E))     // ظهر مشرق
    Prayer.ASR -> listOf(Color(0xFFA45F1E), Color(0xFFCE8A3A))       // عصر
    Prayer.MAGHRIB -> listOf(Color(0xFF7A3418), Color(0xFFB4552A))   // مغرب دافئ
    Prayer.ISHA -> listOf(Color(0xFF2A2118), Color(0xFF4A3826))      // عشاء داكن
}

@Composable
fun PrayerTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    // «الذهبي الداكن» ذاب في الوضع الداكن: سمتان فقط (فاتح/داكن) بهوية واحدة
    val dark = when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT -> false; else -> true }
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = OasisType, content = content)
}
