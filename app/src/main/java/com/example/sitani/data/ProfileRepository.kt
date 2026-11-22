package com.example.sitani.data

import com.example.sitani.SupabaseProvider
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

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

    suspend fun updateMyNama(nama: String) {
        SupabaseProvider.client.postgrest.rpc(
            function = "update_my_nama",
            parameters = buildJsonObject { put("p_nama", nama) }
        )
    }
}
