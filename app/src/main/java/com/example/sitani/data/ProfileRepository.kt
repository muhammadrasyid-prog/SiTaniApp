package com.example.sitani.data

import com.example.sitani.SupabaseProvider
import io.github.jan.supabase.postgrest.postgrest

class ProfileRepository {
    suspend fun getMyProfile(userId: String): Profile? {
        val dto = SupabaseProvider.client.postgrest["profiles"]
            .select {
                filter {
                    eq("id", userId)
                }
            }
            .decodeList<ProfileDto>()
            .firstOrNull()
        return dto?.toProfile()
    }
}
