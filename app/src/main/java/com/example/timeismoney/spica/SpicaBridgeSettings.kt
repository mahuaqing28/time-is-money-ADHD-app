package com.example.timeismoney.spica

import android.content.Context

data class SpicaBridgeSettings(
    val bridgeUrl: String,
    val token: String,
    val syncEnabled: Boolean,
    val lastSyncAt: Long,
    val lastSyncMessage: String
) {
    val isConfigured: Boolean
        get() = bridgeUrl.isNotBlank() && token.isNotBlank()
}

class SpicaBridgeSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    fun read(): SpicaBridgeSettings {
        return SpicaBridgeSettings(
            bridgeUrl = preferences.getString(KEY_BRIDGE_URL, "") ?: "",
            token = preferences.getString(KEY_TOKEN, "") ?: "",
            syncEnabled = preferences.getBoolean(KEY_SYNC_ENABLED, false),
            lastSyncAt = preferences.getLong(KEY_LAST_SYNC_AT, 0L),
            lastSyncMessage = preferences.getString(KEY_LAST_SYNC_MESSAGE, "尚未同步") ?: "尚未同步"
        )
    }

    fun save(bridgeUrl: String, token: String, syncEnabled: Boolean) {
        preferences.edit()
            .putString(KEY_BRIDGE_URL, bridgeUrl.trim())
            .putString(KEY_TOKEN, token.trim())
            .putBoolean(KEY_SYNC_ENABLED, syncEnabled)
            .apply()
    }

    fun recordSyncResult(success: Boolean, message: String, now: Long = System.currentTimeMillis()) {
        preferences.edit()
            .putLong(KEY_LAST_SYNC_AT, if (success) now else preferences.getLong(KEY_LAST_SYNC_AT, 0L))
            .putString(KEY_LAST_SYNC_MESSAGE, message)
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "spica_bridge_settings"
        const val KEY_BRIDGE_URL = "bridge_url"
        const val KEY_TOKEN = "token"
        const val KEY_SYNC_ENABLED = "sync_enabled"
        const val KEY_LAST_SYNC_AT = "last_sync_at"
        const val KEY_LAST_SYNC_MESSAGE = "last_sync_message"
    }
}
