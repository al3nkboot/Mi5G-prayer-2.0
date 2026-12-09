package com.midroid.prayertimes

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.prayertimes.update.localizeDigits
import com.midroid.prayertimes.update.parseUpdateJson
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class UpdateParseTest {
    private val json = """
        {"versionCode":25,"versionName":"2.3.0","apk":"https://example.com/app.apk",
         "notes_ar":"ملاحظات","notes_en":"Notes"}
    """.trimIndent()

    @Test fun validParses() {
        val info = parseUpdateJson(json)!!
        assertEquals(25, info.versionCode)
        assertEquals("2.3.0", info.versionName)
        assertEquals("https://example.com/app.apk", info.apkUrl)
        assertEquals("ملاحظات", info.notes(true))
        assertEquals("Notes", info.notes(false))
    }

    @Test fun badInputsGiveNull() {
        assertNull(parseUpdateJson("not json"))
        assertNull(parseUpdateJson("""{"versionCode":0,"apk":"https://example.com/a.apk"}"""))
        assertNull(parseUpdateJson("""{"versionCode":25,"apk":""}"""))
        assertNull(parseUpdateJson("""{"versionCode":25}"""))
        assertNull(parseUpdateJson("""{"versionCode":25,"apk":"http://example.com/a.apk"}"""))
    }

    @Test fun digitsLocalize() {
        assertEquals("٢.٣.٠", localizeDigits("2.3.0", true))
        assertEquals("2.3.0", localizeDigits("2.3.0", false))
    }
}
