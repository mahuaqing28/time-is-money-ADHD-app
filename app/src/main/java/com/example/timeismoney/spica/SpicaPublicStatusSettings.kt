package com.example.timeismoney.spica

import android.content.Context

private const val MAX_FIELD_LENGTH = 120

data class SpicaPublicStatusSettings(
    val tagline: String = "",
    val funnyStatus: String = "",
    val todayBgm: String = ""
)

class SpicaPublicStatusStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    fun read(): SpicaPublicStatusSettings {
        return SpicaPublicStatusSettings(
            tagline = preferences.getString(KEY_TAGLINE, "") ?: "",
            funnyStatus = preferences.getString(KEY_FUNNY_STATUS, "") ?: "",
            todayBgm = preferences.getString(KEY_TODAY_BGM, "") ?: ""
        )
    }

    fun save(tagline: String, funnyStatus: String, todayBgm: String) {
        preferences.edit()
            .putString(KEY_TAGLINE, tagline.trim().take(MAX_FIELD_LENGTH))
            .putString(KEY_FUNNY_STATUS, funnyStatus.trim().take(MAX_FIELD_LENGTH))
            .putString(KEY_TODAY_BGM, todayBgm.trim().take(MAX_FIELD_LENGTH))
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "spica_public_status"
        const val KEY_TAGLINE = "tagline"
        const val KEY_FUNNY_STATUS = "funny_status"
        const val KEY_TODAY_BGM = "today_bgm"
    }
}
