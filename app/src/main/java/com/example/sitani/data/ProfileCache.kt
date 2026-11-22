package com.example.sitani.data

import android.content.Context

class ProfileCache(context: Context) {
    private val prefs = context.getSharedPreferences("profile_cache", Context.MODE_PRIVATE)

    fun save(profile: Profile) {
        prefs.edit()
            .putString("id", profile.id)
            .putString("nama", profile.nama)
            .putString("role", profile.role)
            .putBoolean("is_active", profile.isActive)
            .apply()
    }

    fun load(): Profile? {
        val id = prefs.getString("id", null) ?: return null
        val nama = prefs.getString("nama", "") ?: ""
        val role = prefs.getString("role", "") ?: ""
        val isActive = prefs.getBoolean("is_active", true)
        return Profile(id = id, nama = nama, role = role, isActive = isActive)
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
