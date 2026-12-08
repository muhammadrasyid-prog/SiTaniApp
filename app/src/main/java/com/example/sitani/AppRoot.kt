package com.example.sitani

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.example.sitani.ui.motion.LocalSitaniReduceMotion
import com.example.sitani.ui.motion.rememberIsReduceMotionEnabled
import com.example.sitani.ui.theme.DangerStrong
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.RefreshFailureCause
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
    var pendingSessionSignOut by remember { mutableStateOf<SessionSignOutRequest?>(null) }
    val sessionBusy by SessionGuard.busy.collectAsState()
    val sessionEvent by SessionManager.events.collectAsState()

    fun requestSessionSignOut(message: String, online: Boolean) {
        loginMessage = message
        pendingSessionSignOut = SessionSignOutRequest(message, online)
    }

    Log.d("Auth", "status=$status everAuthenticated=$everAuthenticated profile=${profile?.id}")

    LaunchedEffect(sessionEvent) {
        val event = sessionEvent ?: return@LaunchedEffect
        SessionManager.consumeEvent()
        when (event) {
            is SessionEvent.ProfileUpdated -> profileManager.setProfile(event.profile)
            is SessionEvent.SignOutRequested -> requestSessionSignOut(event.request.message, event.request.online)
        }
    }

    LaunchedEffect(pendingSessionSignOut, sessionBusy) {
        val request = pendingSessionSignOut ?: return@LaunchedEffect
        if (sessionBusy) return@LaunchedEffect
        pendingSessionSignOut = null
        if (!SessionManager.performSignOut(context, request.online)) {
            pendingSessionSignOut = request
        }
    }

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
                            is ProfileLoadResult.Inactive -> requestSessionSignOut(
                                SessionMessages.INACTIVE,
                                SessionManager.isOnline(context)
                            )
                            is ProfileLoadResult.NotFound -> requestSessionSignOut(
                                "Profil akun belum disiapkan. Hubungi superadmin.",
                                SessionManager.isOnline(context)
                            )
                            else -> Unit
                        }
                    }
                } else {
                    when (val result = profileManager.loadForUserStrict(userId)) {
                        is ProfileLoadResult.Success -> {
                            loginMessage = null
                            profileReadyForUser = userId
                        }
                        is ProfileLoadResult.Inactive -> requestSessionSignOut(
                            SessionMessages.INACTIVE,
                            SessionManager.isOnline(context)
                        )
                        is ProfileLoadResult.NotFound -> requestSessionSignOut(
                            "Profil akun belum disiapkan. Hubungi superadmin.",
                            SessionManager.isOnline(context)
                        )
                        is ProfileLoadResult.OfflineNoCache, is ProfileLoadResult.Error -> {
                            profileReadyForUser = userId
                        }
                    }
                }
            }
            is SessionStatus.NotAuthenticated -> {
                if (SessionManager.intentionalSignOut.value || s.isSignOut && !everAuthenticated) {
                    everAuthenticated = false
                    profileReadyForUser = null
                    profileManager.clear()
                    SessionManager.clearIntentionalSignOut()
                } else if (everAuthenticated) {
                    requestSessionSignOut(SessionMessages.INVALID, SessionManager.isOnline(context))
                }
            }
            is SessionStatus.RefreshFailure -> {
                val online = SessionManager.isOnline(context)
                if (s.cause is RefreshFailureCause.NetworkError) {
                    if (!everAuthenticated && !SessionManager.intentionalSignOut.value) {
                        val cached = profileManager.cachedProfile()
                        if (cached != null && cached.isActive) {
                            profileManager.setProfile(cached)
                            profileReadyForUser = cached.id
                            everAuthenticated = true
                        }
                    }
                } else if (everAuthenticated) {
                    requestSessionSignOut(SessionMessages.INVALID, online)
                }
            }
            SessionStatus.Initializing -> Unit
        }
    }

    fun doLogout() {
        scope.launch {
            logoutSyncing = true
            try {
                SessionManager.markIntentionalSignOut()
                if (SessionManager.isOnline(context)) {
                    runCatching { repo.logout() }.onFailure { SupabaseProvider.client.auth.clearSession() }
                } else {
                    SupabaseProvider.client.auth.clearSession()
                }
            } finally {
                logoutSyncing = false
                showLogoutConfirm = false
                pendingLogout = false
            }
        }
    }

    fun requestLogout() {
        if (logoutSyncing) return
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
                SessionGuard.syncStarted()
                val result = try {
                    SyncRepository(context).syncAll()
                } catch (e: Exception) {
                    SyncResult.Gagal(e.message ?: "Tidak dapat menyinkronkan")
                } finally {
                    SessionGuard.syncFinished()
                }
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

    if (logoutSyncing && !showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Menyinkronkan data...") },
            text = { Text("Mohon tunggu sebentar sebelum keluar.") },
            confirmButton = {}
        )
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

    val isReduceMotion = rememberIsReduceMotionEnabled()
    CompositionLocalProvider(LocalSitaniReduceMotion provides isReduceMotion) {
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
                val ready = userId != null && profileReadyForUser == userId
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
}
