package com.midroid.prayertimes.update

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Play flavour: no internet, no update code — same API, does nothing. */
class FlavorUpdateChecker(private val app: Context) : UpdateChecker {
    override suspend fun check(manual: Boolean): UpdateInfo? = null
    override fun download(info: UpdateInfo) {}
}

@Composable
fun ProvideUpdateChecker(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val checker = remember { FlavorUpdateChecker(ctx.applicationContext) }
    CompositionLocalProvider(LocalUpdateChecker provides checker, content = content)
}
