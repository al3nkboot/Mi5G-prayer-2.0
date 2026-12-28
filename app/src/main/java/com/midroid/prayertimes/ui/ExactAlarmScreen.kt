package com.midroid.prayertimes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.midroid.prayertimes.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExactAlarmScreen(granted: Boolean, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = {
        TopAppBar(title = { Text(stringResource(R.string.exact_title)) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = Oasis.gapLg).padding(vertical = Oasis.gapMd), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Notifications, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(Oasis.gapLg))
            Text(stringResource(R.string.exact_body), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Start)
            Spacer(Modifier.height(Oasis.gapXl))
            if (granted) Text(stringResource(R.string.exact_ok), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
            else {
                Button(onClick = onOpenSettings, shape = Oasis.shapeMd, modifier = Modifier.fillMaxWidth().testTag("open_exact")) { Text(stringResource(R.string.exact_open)) }
                TextButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.exact_later)) }
            }
        }
    }
}

@Composable
fun NoticeCard(text: String, action: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth(), shape = Oasis.shapeMd, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Row(Modifier.padding(start = Oasis.gapMd, end = Oasis.gapSm, top = Oasis.gapXs, bottom = Oasis.gapXs), verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            if (action.isNotEmpty()) TextButton(onClick = onClick) { Text(action) } else Spacer(Modifier.height(40.dp))
        }
    }
}
