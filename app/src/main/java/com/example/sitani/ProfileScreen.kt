package com.example.sitani

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.AppDatabase
import com.example.sitani.data.Profile
import com.example.sitani.data.ProfileCache
import com.example.sitani.data.ProfileEntity
import com.example.sitani.data.ProfileRepository
import com.example.sitani.ui.theme.BrandDark
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.SuccessBg
import com.example.sitani.ui.theme.SurfaceWhite
import com.example.sitani.ui.theme.TextSecondary
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.network.sockets.SocketTimeoutException
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    profile: Profile?,
    onProfileUpdated: (Profile) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileRepo = remember { ProfileRepository() }
    val profileCache = remember { ProfileCache(context) }
    val profileDao = remember { AppDatabase.getDatabase(context).profileDao() }
    val auth = remember { SupabaseProvider.client.auth }

    val userEmail = auth.currentUserOrNull()?.email.orEmpty()
    val createdAt = remember { auth.currentUserOrNull()?.createdAt?.toEpochMilliseconds() }

    var nama by remember(profile?.id) { mutableStateOf(profile?.nama.orEmpty()) }
    var namaError by remember { mutableStateOf<String?>(null) }
    var savingNama by remember { mutableStateOf(false) }

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var currentPwError by remember { mutableStateOf<String?>(null) }
    var newPwError by remember { mutableStateOf<String?>(null) }
    var confirmPwError by remember { mutableStateOf<String?>(null) }
    var pwGeneralError by remember { mutableStateOf<String?>(null) }
    var savingPw by remember { mutableStateOf(false) }

    fun mapNetworkError(e: Exception): String {
        return when (e) {
            is RestException -> {
                val msg = e.message?.lowercase().orEmpty()
                when {
                    msg.contains("invalid_credentials") || msg.contains("invalid login credentials") || msg.contains("invalid_grant") ->
                        "Kata sandi saat ini salah."
                    msg.contains("over_request_rate_limit") || msg.contains("429") ->
                        "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."
                    else -> "Terjadi kesalahan. Coba lagi."
                }
            }
            is UnknownHostException, is SocketTimeoutException -> "Tidak ada koneksi internet. Periksa jaringan Anda."
            is HttpRequestException -> {
                val status = Regex("\\d{3}").find(e.message.orEmpty())?.value?.toIntOrNull()
                if (status != null && status >= 500) "Server sedang tidak dapat dihubungi. Coba lagi nanti."
                else "Tidak ada koneksi internet. Periksa jaringan Anda."
            }
            is IOException -> "Tidak ada koneksi internet. Periksa jaringan Anda."
            else -> "Terjadi kesalahan. Coba lagi."
        }
    }

    val initials = remember(profile?.nama) {
        val n = profile?.nama?.trim().orEmpty()
        if (n.isBlank()) "-"
        else n.split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
            .map { it.first().uppercaseChar() }.joinToString("").ifBlank { "-" }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")) }

    Scaffold(
        topBar = {
            Surface(color = BrandDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Text("Profil Saya", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.size(72.dp).background(BrandPrimary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initials, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(profile?.nama?.ifBlank { "-" } ?: "-", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(userEmail.ifBlank { "-" }, fontSize = 13.sp, color = TextSecondary)
                    Surface(color = SuccessBg, shape = RoundedCornerShape(20.dp)) {
                        Text(
                            text = when (profile?.role) {
                                "superadmin" -> "Superadmin"
                                "admin" -> "Admin"
                                else -> profile?.role?.ifBlank { "-" } ?: "-"
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            fontSize = 12.sp,
                            color = BrandPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (createdAt != null) {
                        Text("Akun dibuat: ${dateFmt.format(Date(createdAt))}", fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }

            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ubah Nama", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    OutlinedTextField(
                        value = nama,
                        onValueChange = { if (it.length <= 50) { nama = it; namaError = null } },
                        label = { Text("Nama") },
                        singleLine = true,
                        isError = namaError != null,
                        supportingText = { Text("${nama.length}/50") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    namaError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                    Button(
                        onClick = {
                            val trimmed = nama.trim()
                            if (trimmed.isBlank()) { namaError = "Nama wajib diisi."; return@Button }
                            if (trimmed.length > 50) { namaError = "Nama maksimal 50 karakter."; return@Button }
                            scope.launch {
                                savingNama = true
                                namaError = null
                                try {
                                    profileRepo.updateMyNama(trimmed)
                                    val p = profile
                                    if (p != null) {
                                        val updated = p.copy(nama = trimmed)
                                        profileCache.save(updated)
                                        profileDao.upsert(ProfileEntity(updated.id, updated.nama, updated.role, updated.isActive))
                                        onProfileUpdated(updated)
                                    }
                                    Toast.makeText(context, "Nama berhasil diperbarui", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    val mapped = mapNetworkError(e)
                                    namaError = if (mapped.contains("koneksi internet", true) || mapped.contains("Server sedang", true))
                                        "Mengubah profil membutuhkan koneksi internet" else mapped
                                } finally {
                                    savingNama = false
                                }
                            }
                        },
                        enabled = !savingNama,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (savingNama) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Text("Simpan")
                    }
                }
            }

            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ganti Kata Sandi", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    PasswordField("Kata sandi saat ini", currentPassword, showCurrent, { currentPassword = it; currentPwError = null; pwGeneralError = null }, { showCurrent = !showCurrent }, currentPwError)
                    PasswordField("Kata sandi baru", newPassword, showNew, { newPassword = it; newPwError = null; pwGeneralError = null }, { showNew = !showNew }, newPwError)
                    PasswordField("Ulangi kata sandi baru", confirmPassword, showConfirm, { confirmPassword = it; confirmPwError = null; pwGeneralError = null }, { showConfirm = !showConfirm }, confirmPwError)

                    pwGeneralError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }

                    Button(
                        onClick = {
                            currentPwError = null; newPwError = null; confirmPwError = null; pwGeneralError = null
                            var hasErr = false
                            if (currentPassword.isBlank()) { currentPwError = "Kata sandi saat ini wajib diisi."; hasErr = true }
                            if (newPassword.length < 8) { newPwError = "Kata sandi baru minimal 8 karakter."; hasErr = true }
                            if (confirmPassword != newPassword) { confirmPwError = "Ulangi kata sandi tidak sama."; hasErr = true }
                            if (newPassword.isNotBlank() && newPassword == currentPassword) { newPwError = "Kata sandi baru tidak boleh sama dengan kata sandi lama."; hasErr = true }
                            if (hasErr) return@Button
                            val email = userEmail
                            if (email.isBlank()) { pwGeneralError = "Email user tidak ditemukan."; return@Button }

                            scope.launch {
                                savingPw = true
                                try {
                                    try {
                                        auth.signInWith(Email) {
                                            this.email = email
                                            this.password = currentPassword
                                        }
                                    } catch (e: Exception) {
                                        val mapped = mapNetworkError(e)
                                        if (mapped == "Kata sandi saat ini salah.") currentPwError = mapped
                                        else pwGeneralError = mapped
                                        return@launch
                                    }
                                    auth.updateUser { password = newPassword }
                                    currentPassword = ""; newPassword = ""; confirmPassword = ""
                                    Toast.makeText(context, "Kata sandi berhasil diubah", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    pwGeneralError = mapNetworkError(e)
                                } finally {
                                    savingPw = false
                                }
                            }
                        },
                        enabled = !savingPw,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (savingPw) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Text("Ganti Kata Sandi")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PasswordField(
    label: String,
    value: String,
    visible: Boolean,
    onValueChange: (String) -> Unit,
    onToggle: () -> Unit,
    error: String?
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = onToggle) {
                Icon(
                    painter = painterResource(id = if (visible) R.drawable.ic_visibility else R.drawable.ic_visibility_off),
                    contentDescription = if (visible) "Sembunyikan" else "Tampilkan"
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
}