package com.example.timeismoney.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MutteringDigest(
    val summary: String,
    val generatedAt: Long
) {
    val dateLabel: String
        get() = SimpleDateFormat("MM-dd", Locale.getDefault()).format(Date(generatedAt))
}

object MutteringDigestStore {
    private const val PREF_NAME = "muttering_digest"
    private const val KEY_SUMMARY = "latest_summary"
    private const val KEY_GENERATED_AT = "latest_generated_at"

    fun saveLatest(context: Context, summary: String, generatedAt: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SUMMARY, summary)
            .putLong(KEY_GENERATED_AT, generatedAt)
            .apply()
    }

    fun readLatest(context: Context): MutteringDigest? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val summary = prefs.getString(KEY_SUMMARY, null)?.trim().orEmpty()
        if (summary.isBlank()) return null

        return MutteringDigest(
            summary = summary,
            generatedAt = prefs.getLong(KEY_GENERATED_AT, System.currentTimeMillis())
        )
    }
}
