package com.example.sitani

import android.util.Log
import android.util.Patterns
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.layout.AdaptiveStatusBarEffect
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.DangerStrong
import com.example.sitani.ui.theme.SurfaceWhite
import com.example.sitani.ui.theme.TextPlaceholder
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.network.sockets.SocketTimeoutException
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.UnknownHostException

@Composable
fun LoginScreen(
    repo: AuthRepository,
    message: String? = null,
    onMessageConsumed: () -> Unit = {}
) {
    AdaptiveStatusBarEffect(isDarkHeader = true)

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var generalError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(message) {
        if (message != null) {
            generalError = message
            onMessageConsumed()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        LoginHero()

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Form Header
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Masuk ke SITANI",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14231A),
                        lineHeight = 34.sp
                    )
                    Text(
                        text = "Gunakan akun organisasi Anda untuk melanjutkan.",
                        fontSize = 15.sp,
                        color = Color(0xFF5B6659),
                        lineHeight = 22.sp
                    )
                }

                // Field 1: Email
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Email",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF14231A)
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            emailError = null
                            generalError = null
                        },
                        placeholder = { Text("user@sitani.id", fontSize = 15.sp, color = TextPlaceholder) },
                        singleLine = true,
                        isError = emailError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFF14231A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandPrimary,
                            unfocusedBorderColor = Color(0xFFE3E9E5),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            errorBorderColor = DangerStrong
                        )
                    )
                    emailError?.let {
                        Text(it, color = DangerStrong, fontSize = 12.sp)
                    }
                }

                // Field 2: Kata Sandi
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Kata sandi",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF14231A)
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            passwordError = null
                            generalError = null
                        },
                        placeholder = { Text("••••••••••", fontSize = 15.sp, color = TextPlaceholder) },
                        singleLine = true,
                        isError = passwordError != null,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    painter = painterResource(
                                        id = if (showPassword) R.drawable.ic_visibility else R.drawable.ic_visibility_off
                                    ),
                                    contentDescription = if (showPassword) "Sembunyikan kata sandi" else "Tampilkan kata sandi",
                                    tint = Color(0xFF5B6659)
                                )
                            }
                        },
                        textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFF14231A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandPrimary,
                            unfocusedBorderColor = Color(0xFFE3E9E5),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            errorBorderColor = DangerStrong
                        )
                    )
                    passwordError?.let {
                        Text(it, color = DangerStrong, fontSize = 12.sp)
                    }
                }

                generalError?.let {
                    Text(it, color = DangerStrong, fontSize = 13.sp)
                }

                // Submit Button
                Button(
                    onClick = {
                        emailError = null
                        passwordError = null
                        generalError = null

                        val trimmedEmail = email.trim()
                        var hasError = false

                        if (trimmedEmail.isEmpty()) {
                            emailError = "Email tidak boleh kosong."
                            hasError = true
                        } else if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                            emailError = "Format email tidak valid."
                            hasError = true
                        }

                        if (password.isEmpty()) {
                            passwordError = "Kata sandi tidak boleh kosong."
                            hasError = true
                        }

                        if (hasError) return@Button

                        scope.launch {
                            loading = true
                            try {
                                repo.login(trimmedEmail, password)
                            } catch (e: RestException) {
                                Log.e("LoginScreen", "RestException: ${e.message}", e)
                                val errorMsg = e.message?.lowercase() ?: ""
                                generalError = when {
                                    errorMsg.contains("invalid_credentials") ||
                                            errorMsg.contains("invalid login credentials") ||
                                            errorMsg.contains("invalid_grant") ->
                                        "Email atau kata sandi salah."
                                    errorMsg.contains("email_not_confirmed") ->
                                        "Email belum dikonfirmasi."
                                    errorMsg.contains("over_request_rate_limit") ||
                                            errorMsg.contains("429") ->
                                        "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."
                                    else -> "Terjadi kesalahan. Coba lagi."
                                }
                            } catch (e: UnknownHostException) {
                                Log.e("LoginScreen", "UnknownHostException: ${e.message}", e)
                                generalError = "Tidak ada koneksi internet. Periksa jaringan Anda."
                            } catch (e: SocketTimeoutException) {
                                Log.e("LoginScreen", "SocketTimeoutException: ${e.message}", e)
                                generalError = "Tidak ada koneksi internet. Periksa jaringan Anda."
                            } catch (e: HttpRequestException) {
                                Log.e("LoginScreen", "HttpRequestException: ${e.message}", e)
                                val statusCode = e.message?.let { msg ->
                                    Regex("\\d{3}").find(msg)?.value?.toIntOrNull()
                                }
                                generalError = when {
                                    statusCode != null && statusCode >= 500 ->
                                        "Server sedang tidak dapat dihubungi. Coba lagi nanti."
                                    else -> "Tidak ada koneksi internet. Periksa jaringan Anda."
                                }
                            } catch (e: IOException) {
                                Log.e("LoginScreen", "IOException: ${e.message}", e)
                                generalError = "Tidak ada koneksi internet. Periksa jaringan Anda."
                            } catch (e: Exception) {
                                Log.e("LoginScreen", "Unknown exception: ${e.message}", e)
                                generalError = "Terjadi kesalahan. Coba lagi."
                            } finally {
                                loading = false
                            }
                        }
                    },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandPrimary,
                        contentColor = Color(0xFFF5F3EA)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color(0xFFF5F3EA),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Masuk",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Footer Text
                Text(
                    text = "Lupa kata sandi? Hubungi admin organisasi Anda.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF5B6659),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun LoginHero() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Color(0xFF0F2A1B))
    ) {
        // Terrace waves (sawah terasering) based on Figma CSS specs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val terraceWidth = 640.dp.toPx()
            val radius = terraceWidth / 2f
            val centerX = size.width / 2f

            // Terrace 1: top = 196dp, color = rgba(45, 122, 79, 0.22)
            drawCircle(
                color = Color(0x382D7A4F),
                radius = radius,
                center = Offset(centerX, 196.dp.toPx() + radius)
            )
            // Terrace 2: top = 224dp, color = rgba(45, 122, 79, 0.38)
            drawCircle(
                color = Color(0x612D7A4F),
                radius = radius,
                center = Offset(centerX, 224.dp.toPx() + radius)
            )
            // Terrace 3: top = 252dp, color = rgba(45, 122, 79, 0.54)
            drawCircle(
                color = Color(0x8A2D7A4F),
                radius = radius,
                center = Offset(centerX, 252.dp.toPx() + radius)
            )
            // Terrace 4: top = 280dp, color = rgba(45, 122, 79, 0.70)
            drawCircle(
                color = Color(0xB32D7A4F),
                radius = radius,
                center = Offset(centerX, 280.dp.toPx() + radius)
            )
            // Terrace 5: top = 308dp, color = rgba(45, 122, 79, 0.86)
            drawCircle(
                color = Color(0xDB2D7A4F),
                radius = radius,
                center = Offset(centerX, 308.dp.toPx() + radius)
            )
        }

        // Sun & Text Layout based on Figma CSS specs
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Logo element: top = 84dp, end = 34dp (searah posisi sun di Figma)
            Surface(
                shape = CircleShape,
                color = BrandPrimary,
                modifier = Modifier
                    .padding(top = 50.dp, end = 34.dp)
                    .size(56.dp)
                    .align(Alignment.TopEnd)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sitani_leaf),
                        contentDescription = "Logo SITANI",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            // SITANI Title & Tagline
            Column(
                modifier = Modifier
                    .padding(start = 24.dp, top = 40.dp)
                    .align(Alignment.TopStart)
            ) {
                Text(
                    text = "SITANI",
                    color = Color(0xFFF5F3EA),
                    fontSize = 60.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.02).sp,
                    lineHeight = 56.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Sistem Informasi Pertanian",
                    color = Color(0xFFA9BFB0),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }
    }
}
