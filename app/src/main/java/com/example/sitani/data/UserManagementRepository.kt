package com.example.sitani.data

import android.util.Log
import com.example.sitani.SupabaseProvider
import io.github.jan.supabase.functions.functions
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class ManagedUser(
    val id: String,
    val nama: String? = null,
    val role: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null,
    val email: String? = null
)

@Serializable
private data class UsersResponse(
    val ok: Boolean = false,
    val users: List<ManagedUser> = emptyList(),
    val error: String? = null
)

@Serializable
private data class ActionResponse(
    val ok: Boolean = false,
    val error: String? = null
)

@Serializable
private data class ListRequest(val action: String)

@Serializable
private data class CreateRequest(
    val action: String,
    val nama: String,
    val email: String,
    val password: String,
    val role: String
)

@Serializable
private data class UpdateRequest(
    val action: String,
    @SerialName("user_id") val userId: String,
    val nama: String? = null,
    val role: String? = null
)

@Serializable
private data class SetActiveRequest(
    val action: String,
    @SerialName("user_id") val userId: String,
    @SerialName("is_active") val isActive: Boolean
)

@Serializable
private data class ResetPasswordRequest(
    val action: String,
    @SerialName("user_id") val userId: String,
    val password: String
)

class ManageUsersException(message: String) : Exception(message)
class ManageUsersDecodeException(message: String, cause: Throwable? = null) : Exception(message, cause)

class UserManagementRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private data class RawResponse(val status: Int, val body: String)

    private suspend inline fun <reified T : Any> invoke(request: T): RawResponse {
        val requestBody = json.encodeToString(request)
        Log.d("KelolaUser", "REQUEST: $requestBody")

        val response: HttpResponse = try {
            SupabaseProvider.client.functions.invoke(
                function = "manage-users"
            ) {
                setBody(TextContent(requestBody, ContentType.Application.Json))
            }
        } catch (e: Exception) {
            Log.e("KelolaUser", "invoke transport error type=${e::class.java.name} message=${e.message} status=- body=", e)
            throw e
        }

        val rawBody = try {
            response.bodyAsText()
        } catch (e: Exception) {
            Log.e(
                "KelolaUser",
                "read body error status=${response.status.value} type=${e::class.java.name} message=${e.message} body=",
                e
            )
            throw e
        }

        val status = response.status.value
        Log.d("KelolaUser", "status=$status body=$rawBody")

        if (!response.status.isSuccess()) {
            val err = extractError(rawBody)
            Log.e(
                "KelolaUser",
                "http error status=$status type=HttpStatus message=${err ?: response.status.toString()} body=$rawBody"
            )
            throw ManageUsersException(err ?: "Terjadi kesalahan. Coba lagi.")
        }

        return RawResponse(status, rawBody)
    }

    private fun extractError(rawBody: String): String? {
        return runCatching {
            val obj = json.parseToJsonElement(rawBody) as? JsonObject ?: return null
            obj["error"]?.jsonPrimitive?.content
        }.getOrNull()
    }

    private fun parseActionResponse(raw: RawResponse) {
        val parsed = try {
            json.decodeFromString<ActionResponse>(raw.body)
        } catch (e: Exception) {
            Log.e("KelolaUser", "decode action error status=${raw.status} type=${e::class.java.name} message=${e.message} body=${raw.body}", e)
            val err = extractError(raw.body)
            if (err != null) throw ManageUsersException(err)
            throw ManageUsersDecodeException("Data dari server tidak bisa dibaca", e)
        }
        if (!parsed.ok) {
            throw ManageUsersException(parsed.error ?: "Terjadi kesalahan. Coba lagi.")
        }
    }

    suspend fun listUsers(): List<ManagedUser> {
        val raw = try {
            invoke(ListRequest(action = "list"))
        } catch (e: ManageUsersException) {
            throw e
        } catch (e: ManageUsersDecodeException) {
            throw e
        } catch (e: Exception) {
            Log.e("KelolaUser", "listUsers error status=- type=${e::class.java.name} message=${e.message} body=", e)
            throw e
        }

        val parsed = try {
            json.decodeFromString<UsersResponse>(raw.body)
        } catch (e: Exception) {
            Log.e("KelolaUser", "decode list error status=${raw.status} type=${e::class.java.name} message=${e.message} body=${raw.body}", e)
            val err = extractError(raw.body)
            if (err != null) throw ManageUsersException(err)
            throw ManageUsersDecodeException("Data dari server tidak bisa dibaca", e)
        }

        if (!parsed.ok && parsed.error != null) {
            throw ManageUsersException(parsed.error)
        }
        return parsed.users
    }

    suspend fun createUser(nama: String, email: String, password: String, role: String) {
        try {
            val raw = invoke(CreateRequest(action = "create", nama = nama, email = email, password = password, role = role))
            parseActionResponse(raw)
        } catch (e: ManageUsersException) {
            throw e
        } catch (e: ManageUsersDecodeException) {
            throw e
        } catch (e: Exception) {
            Log.e("KelolaUser", "createUser error status=- type=${e::class.java.name} message=${e.message} body=", e)
            throw e
        }
    }

    suspend fun updateUser(userId: String, nama: String? = null, role: String? = null) {
        try {
            val raw = invoke(UpdateRequest(action = "update", userId = userId, nama = nama, role = role))
            parseActionResponse(raw)
        } catch (e: ManageUsersException) {
            throw e
        } catch (e: ManageUsersDecodeException) {
            throw e
        } catch (e: Exception) {
            Log.e("KelolaUser", "updateUser error status=- type=${e::class.java.name} message=${e.message} body=", e)
            throw e
        }
    }

    suspend fun setActive(userId: String, isActive: Boolean) {
        try {
            val raw = invoke(SetActiveRequest(action = "set_active", userId = userId, isActive = isActive))
            parseActionResponse(raw)
        } catch (e: ManageUsersException) {
            throw e
        } catch (e: ManageUsersDecodeException) {
            throw e
        } catch (e: Exception) {
            Log.e("KelolaUser", "setActive error status=- type=${e::class.java.name} message=${e.message} body=", e)
            throw e
        }
    }

    suspend fun resetPassword(userId: String, password: String) {
        try {
            val raw = invoke(ResetPasswordRequest(action = "reset_password", userId = userId, password = password))
            parseActionResponse(raw)
        } catch (e: ManageUsersException) {
            throw e
        } catch (e: ManageUsersDecodeException) {
            throw e
        } catch (e: Exception) {
            Log.e("KelolaUser", "resetPassword error status=- type=${e::class.java.name} message=${e.message} body=", e)
            throw e
        }
    }
}