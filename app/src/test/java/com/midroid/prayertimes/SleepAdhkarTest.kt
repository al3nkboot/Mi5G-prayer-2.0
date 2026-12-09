package com.midroid.prayertimes

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.prayertimes.data.Adhkar
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class) @Config(sdk = [35])
class SleepAdhkarTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()

    @Test fun sleepHas13ItemsWithRefs() {
        val extra = Adhkar.loadExtra(ctx)
        assertEquals(13, extra.sleep.size)
        assertTrue(extra.sleep.all { it.id > 0 && it.text.isNotBlank() && it.count > 0 && it.ref.isNotBlank() })
        // existing sections untouched
        assertEquals(8, extra.after.size)
        assertEquals(1, extra.waking.size)
    }
}
