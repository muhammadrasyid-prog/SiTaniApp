package com.example.sitani.data

import kotlinx.serialization.Serializable

@Serializable
data class ProfileRemoteDto(
    val id: String,
    val nama: String? = null,
    val role: String? = null,
    val is_active: Boolean = true
)

fun ProfileRemoteDto.toEntity(): ProfileEntity = ProfileEntity(
    id = id,
    nama = nama,
    role = role,
    isActive = is_active
)
