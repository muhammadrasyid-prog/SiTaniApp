package com.example.sitani

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.sitani.data.AppDatabase
import com.example.sitani.data.ProfileLoadResult
import com.example.sitani.data.ProfileSessionManager
import com.example.sitani.data.SyncRepository
import com.example.sitani.data.SyncResult
import com.example.sitani.ui.theme.DangerStrong
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val repo = remember { AuthRepository() }
    val scope = rememberCoroutineScope()
    val status by repo.sessionStatus.collectAsState()
    val profileManager = remember { ProfileSessionManager(context) }
    val profile by profileManager.profile.collectAsState()

    var everAuthenticated by rememberSaveable { mutableStateOf(false) }
    var loginMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var profileReadyForUser by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingLogout by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var logoutSyncing by remember { mutableStateOf(false) }

    Log.d("Auth", "status=$status everAuthenticated=$everAuthenticated profile=${profile?.id}")

    LaunchedEffect(status) {
        when (val s = status) {
            is SessionStatus.Authenticated -> {
                everAuthenticated = true
                val userId = s.session.user?.id ?: return@LaunchedEffect
                if (profileReadyForUser == userId) return@LaunchedEffect

                val cached = profileManager.cachedProfile()
                if (cached != null && cached.id == userId && cached.isActive) {
                    profileManager.setProfile(cached)
                    profileReadyForUser = userId
                    loginMessage = null
                    scope.launch {
                        when (val result = profileManager.refreshFromRemote(userId)) {
                            is ProfileLoadResult.Inactive -> {
                                profileReadyForUser = null
                                loginMessage = "Akun Anda dinonaktifkan. Hubungi superadmin."
                                repo.logout()
                            }
                            is ProfileLoadResult.NotFound -> {
                                profileReadyForUser = null
                                loginMessage = "Profil akun belum disiapkan. Hubungi superadmin."
                                repo.logout()
                            }
                            else -> Unit
                        }
                    }
                } else {
                    when (val result = profileManager.loadForUserStrict(userId)) {
                        is ProfileLoadResult.Success -> {
                            loginMessage = null
                            profileReadyForUser = userId
                        }
                        is ProfileLoadResult.Inactive -> {
                            profileReadyForUser = null
                            loginMessage = "Akun Anda dinonaktifkan. Hubungi superadmin."
                            repo.logout()
                        }
                        is ProfileLoadResult.NotFound -> {
                            profileReadyForUser = null
                            loginMessage = "Profil akun belum disiapkan. Hubungi superadmin."
                            repo.logout()
                        }
                        is ProfileLoadResult.OfflineNoCache, is ProfileLoadResult.Error -> {
                            profileReadyForUser = null
                            loginMessage = "Profil akun belum disiapkan. Hubungi superadmin."
                            repo.logout()
                        }
                    }
                }
            }
            is SessionStatus.NotAuthenticated -> {
                everAuthenticated = false
                profileReadyForUser = null
                profileManager.clear()
            }
            SessionStatus.Initializing,
            is SessionStatus.RefreshFailure -> Unit
        }
    }

    fun doLogout() {
        scope.launch {
            logoutSyncing = true
            try {
                repo.logout()
            } finally {
                logoutSyncing = false
                showLogoutConfirm = false
                pendingLogout = false
            }
        }
    }

    fun requestLogout() {
        scope.launch {
            val db = AppDatabase.getDatabase(context)
            val unsynced = db.penjualanPanenDao().getUnsyncedCount().first() +
                db.perawatanLahanDao().getUnsyncedCount().first() +
                db.kepentinganUmumDao().getUnsyncedCount().first() +
                db.pupukMasukDao().getUnsyncedCount().first() +
                db.pupukTerpakaiDao().getUnsyncedCount().first()
            if (unsynced > 0) {
                pendingLogout = true
                logoutSyncing = true
                val result = SyncRepository(context).syncAll()
                logoutSyncing = false
                val stillUnsynced = db.penjualanPanenDao().getUnsyncedCount().first() +
                    db.perawatanLahanDao().getUnsyncedCount().first() +
                    db.kepentinganUmumDao().getUnsyncedCount().first() +
                    db.pupukMasukDao().getUnsyncedCount().first() +
                    db.pupukTerpakaiDao().getUnsyncedCount().first()
                if (result is SyncResult.Berhasil && stillUnsynced == 0) {
                    doLogout()
                } else {
                    showLogoutConfirm = true
                }
            } else {
                doLogout()
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { if (!logoutSyncing) { showLogoutConfirm = false; pendingLogout = false } },
            title = { Text("Data belum tersinkron") },
            text = { Text("Ada data belum tersinkron, tetap keluar?") },
            confirmButton = {
                TextButton(onClick = { if (!logoutSyncing) doLogout() }) {
                    Text("Tetap keluar", color = DangerStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!logoutSyncing) { showLogoutConfirm = false; pendingLogout = false } }) {
                    Text("Batal")
                }
            }
        )
    }

    when (val s = status) {
        is SessionStatus.Initializing -> {
            if (everAuthenticated) {
                MainScreen(
                    profile = profile,
                    onLogout = { requestLogout() },
                    onProfileUpdated = { profileManager.setProfile(it) }
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
        }

        is SessionStatus.Authenticated -> {
            val userId = s.session.user?.id
            val ready = userId != null && profileReadyForUser == userId && profile != null
            if (ready) {
                MainScreen(
                    profile = profile,
                    onLogout = { requestLogout() },
                    onProfileUpdated = { profileManager.setProfile(it) }
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
        }

        else -> {
            if (everAuthenticated) {
                MainScreen(
                    profile = profile,
                    onLogout = { requestLogout() },
                    onProfileUpdated = { profileManager.setProfile(it) }
                )
            } else {
                LoginScreen(repo, message = loginMessage, onMessageConsumed = { loginMessage = null })
            }
        }
    }
}
