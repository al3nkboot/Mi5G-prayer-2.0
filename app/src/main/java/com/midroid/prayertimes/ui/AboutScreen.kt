package com.midroid.prayertimes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.midroid.prayertimes.BuildConfig
import com.midroid.prayertimes.R
import com.midroid.prayertimes.update.LocalUpdateChecker
import com.midroid.prayertimes.update.UpdateChecker
import com.midroid.prayertimes.update.UpdateInfo
import kotlinx.coroutines.launch

const val ADHAN_URL = "https://www.youtube.com/watch?v=rp1FyMSxehE"
const val CHANNEL_URL = "https://www.youtube.com/channel/UCox8SYPdFsv-ClZoyzIJR1w"
const val PAYPAL_URL = "https://paypal.me/Midroid5G"
const val DEVELOPER_X_URL = "https://x.com/midroid5G"
const val PRIVACY_POLICY_URL = "https://al3nkboot.github.io/Mi5G-prayer-2.0/privacy-policy.html"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    version: String,
    onBack: () -> Unit,
    checker: UpdateChecker? = LocalUpdateChecker.current,
    onUpdateFound: (UpdateInfo) -> Unit = {},
) {
    val uri = LocalUriHandler.current
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = {
        TopAppBar(title = { Text(stringResource(R.string.about_title)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(horizontal = Oasis.gapLg).padding(vertical = Oasis.gapMd)) {
            Row(Modifier.fillMaxWidth().clip(Oasis.shapeLg).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, Oasis.shapeLg).padding(Oasis.gapLg), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_qibla), null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(40.dp))
                Spacer(Modifier.width(Oasis.gapMd))
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.version_fmt, version), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (checker != null) {
                var checking by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                OutlinedButton(
                    onClick = {
                        if (!checking) {
                            checking = true
                            scope.launch {
                                try {
                                    checker.check(manual = true)?.let(onUpdateFound)
                                } finally {
                                    checking = false
                                }
                            }
                        }
                    },
                    enabled = !checking,
                    shape = Oasis.shapeMd,
                    modifier = Modifier.fillMaxWidth().padding(top = Oasis.gapMd).testTag("check_update"),
                ) { Text(stringResource(R.string.update_check)) }
            }
            if (BuildConfig.SHOW_PAYPAL) {
                Head(stringResource(R.string.support_title)); Body(stringResource(R.string.support_body))
                Link("PayPal — https://paypal.me/Midroid5G (@Midroid5G)") { runCatching { uri.openUri(PAYPAL_URL) } }
            }
            Link("X (Twitter) — @midroid5G — https://x.com/midroid5G") { runCatching { uri.openUri(DEVELOPER_X_URL) } }
            Head(stringResource(R.string.privacy_title)); Body(stringResource(R.string.privacy_body))
            Link(stringResource(R.string.privacy_policy_link)) { runCatching { uri.openUri(PRIVACY_POLICY_URL) } }
            Head(stringResource(R.string.adhan_attr_title)); Body(stringResource(R.string.adhan_attr_body))
            Link(stringResource(R.string.source_link)) { uri.openUri(ADHAN_URL) }
            Link("بيت المسلم - Muslim House — $CHANNEL_URL") { uri.openUri(CHANNEL_URL) }
            Head(stringResource(R.string.other_credits)); Body(stringResource(R.string.other_credits_body))
            Link("adhan-java — MIT — github.com/batoulapps/adhan-java") { uri.openUri("https://github.com/batoulapps/adhan-java") }
            Link("GeoNames — CC BY 4.0 — geonames.org") { uri.openUri("https://www.geonames.org/") }
        }
    }
}

@Composable private fun Head(t: String) = Text(t, Modifier.padding(top = Oasis.gapXl, bottom = 6.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
@Composable private fun Body(t: String) = Text(t, style = MaterialTheme.typography.bodyMedium)
@Composable private fun Link(t: String, onClick: () -> Unit) {
    if ((t.firstOrNull()?.code ?: 0) < 0x590) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            TextButton(onClick = onClick, shape = androidx.compose.ui.graphics.RectangleShape, contentPadding = PaddingValues(0.dp), modifier = Modifier.fillMaxWidth()) {
                Text(t, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall)
            }
        }
    } else {
        TextButton(onClick = onClick, shape = androidx.compose.ui.graphics.RectangleShape, contentPadding = PaddingValues(0.dp), modifier = Modifier.fillMaxWidth()) {
            Text(t, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content))
        }
    }
}
