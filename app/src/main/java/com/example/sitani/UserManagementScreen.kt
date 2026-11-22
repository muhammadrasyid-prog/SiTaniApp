package com.example.sitani

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.sitani.data.ManageUsersDecodeException
import com.example.sitani.data.ManageUsersException
import com.example.sitani.data.ManagedUser
import com.example.sitani.data.Profile
import com.example.sitani.data.UserManagementRepository
import com.example.sitani.ui.theme.BrandDark
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.DangerBg
import com.example.sitani.ui.theme.DangerStrong
import com.example.sitani.ui.theme.SuccessBg
import com.example.sitani.ui.theme.SurfaceWhite
import com.example.sitani.ui.theme.TextSecondary
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.network.sockets.SocketTimeoutException
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.UnknownHostException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManagementScreen(
    profile: Profile?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { UserManagementRepository() }
    val currentUserId = profile?.id

    var users by remember { mutableStateOf<List<ManagedUser>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var showAdd by remember { mutableStateOf(false) }
    var selectedUser by remember { mutableStateOf<ManagedUser?>(null) }

    fun mapError(e: Exception): String = when (e) {
        is ManageUsersException -> e.message ?: "Terjadi kesalahan. Coba lagi."
        is ManageUsersDecodeException -> e.message ?: "Data dari server tidak bisa dibaca"
        is UnknownHostException, is SocketTimeoutException, is IOException -> "Tidak ada koneksi internet."
        is HttpRequestException -> {
            val status = Regex("\\d{3}").find(e.message.orEmpty())?.value?.toIntOrNull()
            if (status != null && status >= 500) "Server sedang tidak dapat dihubungi. Coba lagi nanti."
            else "Tidak ada koneksi internet."
        }
        is RestException -> e.message ?: "Terjadi kesalahan. Coba lagi."
        else -> e.message ?: "Terjadi kesalahan. Coba lagi."
    }

    fun load(isRefresh: Boolean = false) {
        scope.launch {
            if (isRefresh) refreshing = true else loading = true
            error = null
            try {
                users = repo.listUsers()
            } catch (e: Exception) {
                error = mapError(e)
            } finally {
                loading = false
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        topBar = {
            Surface(color = BrandDark) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Text("Kelola User", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        },
        floatingActionButton = {
            if (error == null && !loading) {
                FloatingActionButton(onClick = { showAdd = true }, containerColor = BrandPrimary, contentColor = Color.White) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah User")
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                error != null -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val msg = if (error!!.contains("koneksi internet", true) || error!!.contains("Server sedang", true))
                        "Kelola User membutuhkan koneksi internet" else error!!
                    Text(msg, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { load() }, colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)) { Text("Coba lagi") }
                }
                else -> PullToRefreshBox(isRefreshing = refreshing, onRefresh = { load(true) }, modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(users, key = { it.id }) { user ->
                            UserCard(user = user, isSelf = user.id == currentUserId, onClick = { selectedUser = user })
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddUserDialog(
            onDismiss = { showAdd = false },
            onSubmit = { nama, email, password, role ->
                repo.createUser(nama, email, password, role)
            },
            onSuccess = {
                showAdd = false
                Toast.makeText(context, "User berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                load()
            },
            mapError = ::mapError
        )
    }

    selectedUser?.let { u ->
        UserActionsSheet(
            user = u,
            isSelf = u.id == currentUserId,
            onDismiss = { selectedUser = null },
            repo = repo,
            mapError = ::mapError,
            onDone = { msg ->
                selectedUser = null
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                load()
            }
        )
    }
}

@Composable
private fun UserCard(user: ManagedUser, isSelf: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(user.nama?.ifBlank { "-" } ?: "-", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (isSelf) Badge("Anda", SuccessBg, BrandPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Badge(if (user.role == "superadmin") "Superadmin" else "Admin", Color(0xFFE8F0FE), Color(0xFF1A73E8))
                    Badge(if (user.isActive) "Aktif" else "Nonaktif", if (user.isActive) SuccessBg else DangerBg, if (user.isActive) BrandPrimary else DangerStrong)
                }
            }
            Text(user.email?.ifBlank { "-" } ?: "-", fontSize = 13.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun Badge(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(20.dp)) {
        Text(text, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 11.sp, color = fg, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddUserDialog(
    onDismiss: () -> Unit,
    onSubmit: suspend (String, String, String, String) -> Unit,
    onSuccess: () -> Unit,
    mapError: (Exception) -> String
) {
    val scope = rememberCoroutineScope()
    var nama by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var role by remember { mutableStateOf("admin") }
    var roleExpanded by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errNama by remember { mutableStateOf<String?>(null) }
    var errEmail by remember { mutableStateOf<String?>(null) }
    var errPw by remember { mutableStateOf<String?>(null) }
    var errGeneral by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Tambah User") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(nama, { nama = it; errNama = null }, label = { Text("Nama") }, singleLine = true, isError = errNama != null, modifier = Modifier.fillMaxWidth())
                errNama?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                OutlinedTextField(email, { email = it; errEmail = null }, label = { Text("Email") }, singleLine = true, isError = errEmail != null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                errEmail?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                OutlinedTextField(
                    password, { password = it; errPw = null }, label = { Text("Kata sandi") }, singleLine = true, isError = errPw != null,
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPw = !showPw }) {
                            Icon(painterResource(if (showPw) R.drawable.ic_visibility else R.drawable.ic_visibility_off), contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                errPw?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }

                ExposedDropdownMenuBox(expanded = roleExpanded, onExpandedChange = { roleExpanded = !roleExpanded }) {
                    OutlinedTextField(
                        value = if (role == "superadmin") "Superadmin" else "Admin",
                        onValueChange = {}, readOnly = true, label = { Text("Role") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(roleExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                        DropdownMenuItem(text = { Text("Admin") }, onClick = { role = "admin"; roleExpanded = false })
                        DropdownMenuItem(text = { Text("Superadmin") }, onClick = { role = "superadmin"; roleExpanded = false })
                    }
                }
                errGeneral?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(
                enabled = !loading,
                onClick = {
                    errNama = null; errEmail = null; errPw = null; errGeneral = null
                    var bad = false
                    if (nama.trim().isBlank()) { errNama = "Nama wajib diisi."; bad = true }
                    if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) { errEmail = "Format email tidak valid."; bad = true }
                    if (password.length < 8) { errPw = "Kata sandi minimal 8 karakter."; bad = true }
                    if (bad) return@Button
                    scope.launch {
                        loading = true
                        try {
                            onSubmit(nama.trim(), email.trim(), password, role)
                            onSuccess()
                        } catch (e: Exception) {
                            errGeneral = mapError(e)
                        } finally { loading = false }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp) else Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = { if (!loading) onDismiss() }) { Text("Batal") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserActionsSheet(
    user: ManagedUser,
    isSelf: Boolean,
    onDismiss: () -> Unit,
    repo: UserManagementRepository,
    mapError: (Exception) -> String,
    onDone: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    var editNama by remember { mutableStateOf(user.nama.orEmpty()) }
    var editRole by remember { mutableStateOf(user.role ?: "admin") }
    var roleExpanded by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showDeactivate by remember { mutableStateOf(false) }
    var resetPw by remember { mutableStateOf("") }
    var showResetPw by remember { mutableStateOf(false) }
    var resetErr by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = { if (!loading) onDismiss() }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(user.nama ?: "-", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(user.email ?: "-", fontSize = 13.sp, color = TextSecondary)

            OutlinedTextField(editNama, { editNama = it }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            ExposedDropdownMenuBox(expanded = roleExpanded, onExpandedChange = { if (!isSelf) roleExpanded = !roleExpanded }) {
                OutlinedTextField(
                    value = if (editRole == "superadmin") "Superadmin" else "Admin",
                    onValueChange = {}, readOnly = true, enabled = !isSelf, label = { Text("Role") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(roleExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                    DropdownMenuItem(text = { Text("Admin") }, onClick = { editRole = "admin"; roleExpanded = false })
                    DropdownMenuItem(text = { Text("Superadmin") }, onClick = { editRole = "superadmin"; roleExpanded = false })
                }
            }
            if (isSelf) Text("Tidak bisa mengubah role akun sendiri.", fontSize = 12.sp, color = TextSecondary)

            err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }

            Button(
                enabled = !loading,
                onClick = {
                    val n = editNama.trim()
                    if (n.isBlank()) { err = "Nama wajib diisi."; return@Button }
                    scope.launch {
                        loading = true; err = null
                        try {
                            repo.updateUser(user.id, nama = n, role = if (isSelf) null else editRole)
                            onDone("User berhasil diperbarui")
                        } catch (e: Exception) { err = mapError(e) } finally { loading = false }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Simpan Perubahan") }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !loading && !isSelf,
                    onClick = { showDeactivate = true },
                    colors = ButtonDefaults.buttonColors(containerColor = if (user.isActive) DangerBg else SuccessBg, contentColor = if (user.isActive) DangerStrong else BrandPrimary),
                    modifier = Modifier.weight(1f)
                ) { Text(if (user.isActive) "Nonaktifkan" else "Aktifkan") }

                Button(
                    enabled = !loading,
                    onClick = { showReset = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE8F0FE), contentColor = Color(0xFF1A73E8)),
                    modifier = Modifier.weight(1f)
                ) { Text("Reset Sandi") }
            }
            if (isSelf) Text("Tidak bisa menonaktifkan akun sendiri.", fontSize = 12.sp, color = TextSecondary)
        }
    }

    if (showDeactivate) {
        AlertDialog(
            onDismissRequest = { if (!loading) showDeactivate = false },
            title = { Text(if (user.isActive) "Nonaktifkan User" else "Aktifkan User") },
            text = { Text(if (user.isActive) "Nonaktifkan akun ${user.nama}? User tidak bisa login." else "Aktifkan kembali akun ${user.nama}?") },
            confirmButton = {
                TextButton(enabled = !loading, onClick = {
                    scope.launch {
                        loading = true; err = null
                        try {
                            repo.setActive(user.id, !user.isActive)
                            showDeactivate = false
                            onDone(if (user.isActive) "User dinonaktifkan" else "User diaktifkan")
                        } catch (e: Exception) { err = mapError(e); showDeactivate = false } finally { loading = false }
                    }
                }) { Text("Ya", color = if (user.isActive) DangerStrong else BrandPrimary) }
            },
            dismissButton = { TextButton(onClick = { if (!loading) showDeactivate = false }) { Text("Batal") } }
        )
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { if (!loading) showReset = false },
            title = { Text("Reset Kata Sandi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Masukkan kata sandi baru untuk ${user.nama}.")
                    OutlinedTextField(
                        resetPw, { resetPw = it; resetErr = null }, label = { Text("Kata sandi baru") }, singleLine = true,
                        visualTransformation = if (showResetPw) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = { IconButton(onClick = { showResetPw = !showResetPw }) { Icon(painterResource(if (showResetPw) R.drawable.ic_visibility else R.drawable.ic_visibility_off), null) } },
                        isError = resetErr != null, modifier = Modifier.fillMaxWidth()
                    )
                    resetErr?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(enabled = !loading, onClick = {
                    if (resetPw.length < 8) { resetErr = "Kata sandi minimal 8 karakter."; return@TextButton }
                    scope.launch {
                        loading = true; resetErr = null
                        try {
                            repo.resetPassword(user.id, resetPw)
                            showReset = false
                            onDone("Kata sandi berhasil direset")
                        } catch (e: Exception) { resetErr = mapError(e) } finally { loading = false }
                    }
                }) { Text("Reset", color = DangerStrong) }
            },
            dismissButton = { TextButton(onClick = { if (!loading) showReset = false }) { Text("Batal") } }
        )
    }
}