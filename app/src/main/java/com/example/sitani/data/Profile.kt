package com.example.sitani.data

import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: String,
    val nama: String? = null,
    val role: String? = null,
    val is_active: Boolean = true
)

data class Profile(
    val id: String,
    val nama: String,
    val role: String,
    val isActive: Boolean
) {
    val isSuperadmin: Boolean get() = role == "superadmin"
}

fun ProfileDto.toProfile(): Profile = Profile(
    id = id,
    nama = nama.orEmpty(),
    role = role.orEmpty(),
    isActive = is_active
)
