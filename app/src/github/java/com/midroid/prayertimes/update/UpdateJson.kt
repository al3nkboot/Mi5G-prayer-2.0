package com.midroid.prayertimes.update

const val UPDATE_URL =
    "https://github.com/al3nkboot/Mi5G-prayer-2.0/releases/latest/download/update.json"

/** Parses the update.json format; null on any problem or a non-HTTPS APK URL. GitHub flavour only. */
fun parseUpdateJson(json: String): UpdateInfo? = runCatching {
    val o = org.json.JSONObject(json)
    val code = o.getInt("versionCode").takeIf { it > 0 } ?: return null
    val apk = o.optString("apk", "").trim()
        .takeIf { it.startsWith("https://", ignoreCase = true) } ?: return null
    UpdateInfo(
        versionCode = code,
        versionName = o.optString("versionName", "").trim(),
        apkUrl = apk,
        notesAr = o.optString("notes_ar", "").trim(),
        notesEn = o.optString("notes_en", "").trim(),
    )
}.getOrNull()
