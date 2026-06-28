package com.notifsync.data

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "notifsync"
    private lateinit var prefs: SharedPreferences

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)
    }

    var serverUrl: String
        get() = prefs.getString("server_url", "") ?: ""
        set(v) = prefs.edit().putString("server_url", v).apply()

    var authToken: String
        get() = prefs.getString("auth_token", "") ?: ""
        set(v) = prefs.edit().putString("auth_token", v).apply()

    var isEnabled: Boolean
        get() = prefs.getBoolean("enabled", true)
        set(v) = prefs.edit().putBoolean("enabled", v).apply()

    var lastSentAt: Long
        get() = prefs.getLong("last_sent_at", 0)
        set(v) = prefs.edit().putLong("last_sent_at", v).apply()

    var totalSent: Int
        get() = prefs.getInt("total_sent", 0)
        set(v) = prefs.edit().putInt("total_sent", v).apply()
}
