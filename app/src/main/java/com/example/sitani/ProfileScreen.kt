package com.example.sitani

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.sitani.ui.theme.BrandPrimary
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
    onBack: () -> Unit = {}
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
        if (n.isBlank()) "UT"
        else n.split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
            .map { it.first().uppercaseChar() }.joinToString("").ifBlank { "UT" }
    }
    val dateFmt = remember { SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("id-ID")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Appbar Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color(0xFF14231A),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Text(
                text = "Profil Saya",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF14231A),
                lineHeight = 28.sp,
                modifier = Modifier.weight(1f)
            )
        }

        // Form Body Scrollable
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // User Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Avatar Circle 72dp
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF2D7A4F),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initials,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF5F3EA),
                                lineHeight = 32.sp
                            )
                        }
                    }

                    // Text Info
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = profile?.nama?.ifBlank { "-" } ?: "-",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF14231A),
                            lineHeight = 26.sp
                        )

                        Text(
                            text = userEmail.ifBlank { "-" },
                            fontSize = 13.sp,
                            color = Color(0xFF5B6659),
                            lineHeight = 18.sp
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFE4F1E8)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)) {
                                    Text(
                                        text = when (profile?.role) {
                                            "superadmin" -> "Superadmin"
                                            "admin" -> "Admin"
                                            else -> profile?.role?.ifBlank { "-" } ?: "-"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF2D7A4F),
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            if (createdAt != null) {
                                Text(
                                    text = "Sejak ${dateFmt.format(Date(createdAt))}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF5B6659),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            // Ubah Nama Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Ubah nama",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14231A),
                        lineHeight = 22.sp
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Nama", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF14231A))
                        OutlinedTextField(
                            value = nama,
                            onValueChange = { if (it.length <= 50) { nama = it; namaError = null } },
                            singleLine = true,
                            isError = namaError != null,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        namaError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                    }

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
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        if (savingNama) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Text("Simpan nama", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF5F3EA))
                    }
                }
            }

            // Ganti Kata Sandi Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Ganti kata sandi",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14231A),
                        lineHeight = 22.sp
                    )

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
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        if (savingPw) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Text("Ganti Kata Sandi", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF5F3EA))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF14231A))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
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
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
    }
}
