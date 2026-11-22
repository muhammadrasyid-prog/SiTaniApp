package com.example.sitani.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey
    val id: String,
    val nama: String?,
    val role: String?,
    val isActive: Boolean
)
