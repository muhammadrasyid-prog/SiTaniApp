package com.example.sitani.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import java.util.Locale

data class SyncTimeSlot(val hour: Int, val minute: Int) {
    fun formatted(): String = String.format(Locale.getDefault(), "%02d.%02d", hour, minute)
    fun toStorageString(): String = String.format(Locale.US, "%02d:%02d", hour, minute)

    fun getLabel(index: Int = 0, total: Int = 1): String {
        return when (hour) {
            in 0..10 -> "Pagi"
            in 11..14 -> "Siang"
            in 15..18 -> "Sore"
            else -> "Malam"
        }
    }

    companion object {
        fun fromStorageString(str: String): SyncTimeSlot? {
            val parts = str.split(":")
            if (parts.size == 2) {
                val h = parts[0].trim().toIntOrNull()
                val m = parts[1].trim().toIntOrNull()
                if (h != null && m != null) return SyncTimeSlot(h, m)
            }
            return null
        }
    }
}

class SyncSettings(context: Context) {
    companion object {
        private val _failedErrorsVersion = MutableStateFlow(0)
        val failedErrorsVersion: StateFlow<Int> = _failedErrorsVersion
    }

    private val prefs: SharedPreferences = context.getSharedPreferences("sync_settings", Context.MODE_PRIVATE)

    var isScheduleEnabled: Boolean
        get() = prefs.getBoolean("schedule_enabled", true)
        set(value) = prefs.edit().putBoolean("schedule_enabled", value).apply()

    var timeSlots: List<SyncTimeSlot>
        get() {
            val raw = prefs.getString("sync_time_slots", null)
            if (raw.isNullOrEmpty()) {
                val legacyMorningH = prefs.getInt("morning_hour", 7)
                val legacyMorningM = prefs.getInt("morning_minute", 0)
                val legacyEveningH = prefs.getInt("evening_hour", 17)
                val legacyEveningM = prefs.getInt("evening_minute", 0)
                return listOf(SyncTimeSlot(legacyMorningH, legacyMorningM), SyncTimeSlot(legacyEveningH, legacyEveningM))
            }
            return raw.split(",")
                .mapNotNull { SyncTimeSlot.fromStorageString(it) }
                .ifEmpty { listOf(SyncTimeSlot(7, 0), SyncTimeSlot(17, 0)) }
        }
        set(value) {
            val raw = value.joinToString(",") { it.toStorageString() }
            prefs.edit().putString("sync_time_slots", raw).apply()
        }

    var lastSyncTime: Long
        get() = prefs.getLong("last_sync_time", 0L)
        set(value) = prefs.edit().putLong("last_sync_time", value).apply()

    var lastSyncResult: String
        get() = prefs.getString("last_sync_result", "") ?: ""
        set(value) = prefs.edit().putString("last_sync_result", value).apply()

    var failedItemErrors: Map<String, String>
        get() {
            val raw = prefs.getString("failed_item_errors", null) ?: return emptyMap()
            return runCatching { Json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
        }
        set(value) {
            prefs.edit()
                .putString("failed_item_errors", Json.encodeToString(value))
                .putInt("failed_count", value.size)
                .apply()
            _failedErrorsVersion.value++
        }

    var failedCount: Int
        get() = prefs.getInt("failed_count", 0)
        set(value) = prefs.edit().putInt("failed_count", value).apply()

    var lastReceivedCount: Int
        get() = prefs.getInt("last_received_count", 0)
        set(value) = prefs.edit().putInt("last_received_count", value).apply()

    var lastPhotoCount: Int
        get() = prefs.getInt("last_photo_count", 0)
        set(value) = prefs.edit().putInt("last_photo_count", value).apply()
}
