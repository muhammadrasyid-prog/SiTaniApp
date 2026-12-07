package com.example.sitani

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.example.sitani.data.ManageUsersDecodeException
import com.example.sitani.data.ManageUsersException
import com.example.sitani.data.ManagedUser
import com.example.sitani.data.Profile
import com.example.sitani.data.UserManagementRepository
import com.example.sitani.ui.theme.*
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.network.sockets.SocketTimeoutException
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.UnknownHostException

private fun getInitials(name: String?): String {
    val n = name?.trim().orEmpty()
    if (n.isBlank()) return "U"
    return n.split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifBlank { "U" }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManagementScreen(
    profile: Profile?,
    onBack: () -> Unit = {}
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

    val activeCount = remember(users) { users.count { it.isActive } }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            if (error == null && !loading) {
                ExtendedFloatingActionButton(
                    onClick = { showAdd = true },
                    containerColor = Color(0xFF2D7A4F),
                    contentColor = Color(0xFFF5F3EA),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.height(56.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Tambah user",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(padding)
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
                    text = "Kelola User",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14231A),
                    lineHeight = 28.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFF2D7A4F)) }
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
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Text(
                                    text = "$activeCount pengguna aktif di organisasi ini.",
                                    fontSize = 14.sp,
                                    color = Color(0xFF5B6659),
                                    lineHeight = 20.sp
                                )
                            }

                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        users.forEachIndexed { index, user ->
                                            if (index > 0) {
                                                HorizontalDivider(color = Color(0xFFE3E9E5))
                                            }
                                            UserCardRow(
                                                user = user,
                                                isSelf = user.id == currentUserId,
                                                onClick = { selectedUser = user }
                                            )
                                        }
                                    }
                                }
                            }
                        }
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
private fun UserCardRow(user: ManagedUser, isSelf: Boolean, onClick: () -> Unit) {
    val initials = remember(user.nama) { getInitials(user.nama) }
    val isSuperadmin = user.role == "superadmin"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar Circle
        Surface(
            shape = CircleShape,
            color = if (isSuperadmin) Color(0xFF2D7A4F) else Color(0xFFE4F1E8),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSuperadmin) Color(0xFFF5F3EA) else Color(0xFF2D7A4F),
                    lineHeight = 19.sp
                )
            }
        }

        // Text Column
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "${user.nama?.ifBlank { "-" } ?: "-"}${if (isSelf) " (Anda)" else ""}",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF14231A),
                lineHeight = 20.sp
            )
            Text(
                text = user.email?.ifBlank { "-" } ?: "-",
                fontSize = 13.sp,
                color = Color(0xFF5B6659),
                lineHeight = 18.sp
            )
        }

        // Right Role Badge & Status
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSuperadmin) Color(0xFFE4F1E8) else Color(0xFFF5F3EA),
                border = if (isSuperadmin) null else BorderStroke(1.dp, Color(0xFFE3E9E5))
            ) {
                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)) {
                    Text(
                        text = if (isSuperadmin) "Superadmin" else "Admin",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSuperadmin) Color(0xFF2D7A4F) else Color(0xFF14231A),
                        lineHeight = 16.sp
                    )
                }
            }

            Text(
                text = if (user.isActive) "Aktif" else "Nonaktif",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF5B6659),
                lineHeight = 16.sp
            )
        }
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

    var editNama by remember(user.id) { mutableStateOf(user.nama.orEmpty()) }
    var editRole by remember(user.id) { mutableStateOf(user.role ?: "admin") }
    var roleExpanded by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showDeactivate by remember { mutableStateOf(false) }
    var resetPw by remember { mutableStateOf("") }
    var showResetPw by remember { mutableStateOf(false) }
    var resetErr by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = { if (!loading) onDismiss() }) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    colors = ButtonDefaults.buttonColors(containerColor = InfoBg, contentColor = InfoText),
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
