package com.example.sitani

import android.util.Log
import android.util.Patterns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.theme.*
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Masuk ke SITANI", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Gunakan akun organisasi Anda untuk melanjutkan.", fontSize = 13.sp, color = TextSecondary)

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        emailError = null
                        generalError = null
                    },
                    label = { Text("Email") },
                    singleLine = true,
                    isError = emailError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                emailError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        passwordError = null
                        generalError = null
                    },
                    label = { Text("Kata sandi") },
                    singleLine = true,
                    isError = passwordError != null,
                    visualTransformation =
                        if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                painter = painterResource(
                                    id = if (showPassword) R.drawable.ic_visibility else R.drawable.ic_visibility_off
                                ),
                                contentDescription = if (showPassword) "Sembunyikan kata sandi" else "Tampilkan kata sandi"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                passwordError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }

                generalError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }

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
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(if (loading) "Memproses..." else "Masuk")
                }
            }
        }
    }
}

@Composable
fun LoginHero() {
    val configuration = LocalConfiguration.current
    val heroHeight = (configuration.screenHeightDp * 0.37f).coerceIn(220f, 380f).dp
    val heroHeightPx = with(LocalDensity.current) { heroHeight.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight)
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
    ) {
        Image(
            painter = painterResource(R.drawable.login_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            BrandDark.copy(alpha = 0.85f)
                        ),
                        startY = heroHeightPx * 0.45f,
                        endY = heroHeightPx
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Text("SITANI", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                "Sistem Informasi Pertanian",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 13.sp
            )
        }
    }
}
