package com.example.sitani.data

import android.content.Context
import android.content.SharedPreferences

class SyncSettings(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("sync_settings", Context.MODE_PRIVATE)

    var isScheduleEnabled: Boolean
        get() = prefs.getBoolean("schedule_enabled", true)
        set(value) = prefs.edit().putBoolean("schedule_enabled", value).apply()

    var morningHour: Int
        get() = prefs.getInt("morning_hour", 7)
        set(value) = prefs.edit().putInt("morning_hour", value).apply()

    var morningMinute: Int
        get() = prefs.getInt("morning_minute", 0)
        set(value) = prefs.edit().putInt("morning_minute", value).apply()

    var eveningHour: Int
        get() = prefs.getInt("evening_hour", 17)
        set(value) = prefs.edit().putInt("evening_hour", value).apply()

    var eveningMinute: Int
        get() = prefs.getInt("evening_minute", 0)
        set(value) = prefs.edit().putInt("evening_minute", value).apply()

    var lastSyncTime: Long
        get() = prefs.getLong("last_sync_time", 0L)
        set(value) = prefs.edit().putLong("last_sync_time", value).apply()

    var lastSyncResult: String
        get() = prefs.getString("last_sync_result", "") ?: ""
        set(value) = prefs.edit().putString("last_sync_result", value).apply()

    var failedCount: Int
        get() = prefs.getInt("failed_count", 0)
        set(value) = prefs.edit().putInt("failed_count", value).apply()
}
