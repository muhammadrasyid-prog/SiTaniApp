package com.example.sitani

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.sitani.data.AppDatabase
import com.example.sitani.data.Profile
import com.example.sitani.data.ProfileRepository
import com.example.sitani.data.SyncRepository
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

const val SESSION_IDLE_LIMIT_DAYS = 7

private const val PROFILE_REFRESH_INTERVAL_MINUTES = 10L
private const val SYNC_BEFORE_SIGNOUT_TIMEOUT_MS = 8_000L
private const val PREFS_NAME = "session_state"
private const val KEY_LAST_FOREGROUND = "last_foreground_time_ms"
private const val KEY_LAST_PROFILE_CHECK = "last_profile_check_ms"

object SessionMessages {
    const val IDLE = "Sesi berakhir karena lama tidak digunakan. Silakan masuk kembali."
    const val IDLE_OFFLINE = "Dibutuhkan koneksi internet untuk masuk kembali. Data Anda yang belum tersinkron aman tersimpan di perangkat."
    const val INVALID = "Sesi berakhir, silakan masuk kembali."
    const val INACTIVE = "Akun Anda dinonaktifkan. Hubungi superadmin."
}

data class SessionSignOutRequest(
    val message: String,
    val online: Boolean
)

sealed interface SessionEvent {
    data class SignOutRequested(val request: SessionSignOutRequest) : SessionEvent
    data class ProfileUpdated(val profile: Profile) : SessionEvent
}

object SessionGuard {
    private val forms = AtomicInteger(0)
    private val syncs = AtomicInteger(0)
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    val hasForm: Boolean get() = forms.get() > 0
    val hasSync: Boolean get() = syncs.get() > 0

    private fun refresh() {
        _busy.value = forms.get() > 0 || syncs.get() > 0
    }

    fun formEntered() {
        forms.incrementAndGet()
        refresh()
    }

    fun formExited() {
        forms.updateAndGet { (it - 1).coerceAtLeast(0) }
        refresh()
    }

    fun syncStarted() {
        syncs.incrementAndGet()
        refresh()
    }

    fun syncFinished() {
        syncs.updateAndGet { (it - 1).coerceAtLeast(0) }
        refresh()
    }
}

private class SessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun lastForegroundTime(): Long = prefs.getLong(KEY_LAST_FOREGROUND, 0L)

    fun markForeground(time: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_FOREGROUND, time).commit()
    }

    fun shouldCheckProfile(now: Long): Boolean {
        val last = prefs.getLong(KEY_LAST_PROFILE_CHECK, 0L)
        if (now - last < TimeUnit.MINUTES.toMillis(PROFILE_REFRESH_INTERVAL_MINUTES)) return false
        prefs.edit().putLong(KEY_LAST_PROFILE_CHECK, now).commit()
        return true
    }
}

object SessionManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val auth get() = SupabaseProvider.client.auth
    private val _events = MutableStateFlow<SessionEvent?>(null)
    val events: StateFlow<SessionEvent?> = _events
    private val _intentionalSignOut = MutableStateFlow(false)
    val intentionalSignOut: StateFlow<Boolean> = _intentionalSignOut

    private var store: SessionStore? = null
    private var profileRepository: ProfileRepository? = null
    private var startJob: Job? = null
    private var installed = false

    private val idleLimitMillis: Long
        get() = if (BuildConfig.DEBUG) {
            TimeUnit.MINUTES.toMillis(30)
        } else {
            TimeUnit.DAYS.toMillis(SESSION_IDLE_LIMIT_DAYS.toLong())
        }

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        store = SessionStore(appContext)
        profileRepository = ProfileRepository()

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                startJob?.cancel()
                startJob = scope.launch { runForegroundCheck(appContext) }
            }

            override fun onStop(owner: LifecycleOwner) {
                startJob?.cancel()
                store?.markForeground()
            }
        })
    }

    fun consumeEvent() {
        _events.value = null
    }

    fun markIntentionalSignOut() {
        _intentionalSignOut.value = true
    }

    fun clearIntentionalSignOut() {
        _intentionalSignOut.value = false
    }

    private fun emitEvent(event: SessionEvent) {
        if (_events.value is SessionEvent.SignOutRequested && event is SessionEvent.ProfileUpdated) return
        _events.value = event
    }

    fun isOnline(context: Context): Boolean {
        val manager = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun performSignOut(context: Context, online: Boolean): Boolean {
        val appContext = context.applicationContext
        if (online && unsyncedCount(appContext) > 0) {
            SessionGuard.syncStarted()
            try {
                withContext(Dispatchers.IO) {
                    withTimeoutOrNull(SYNC_BEFORE_SIGNOUT_TIMEOUT_MS) {
                        SyncRepository(appContext).syncAll()
                    }
                }
            } finally {
                SessionGuard.syncFinished()
            }
        }

        if (SessionGuard.hasForm || SessionGuard.hasSync) return false
        markIntentionalSignOut()
        if (online) {
            runCatching { auth.signOut() }.onFailure { auth.clearSession() }
        } else {
            auth.clearSession()
        }
        return true
    }

    private suspend fun unsyncedCount(context: Context): Int = withContext(Dispatchers.IO) {
        val db = AppDatabase.getDatabase(context)
        db.penjualanPanenDao().getUnsyncedCount().first() +
            db.perawatanLahanDao().getUnsyncedCount().first() +
            db.kepentinganUmumDao().getUnsyncedCount().first() +
            db.pupukMasukDao().getUnsyncedCount().first() +
            db.pupukTerpakaiDao().getUnsyncedCount().first()
    }

    private suspend fun runForegroundCheck(context: Context) {
        SessionGuard.busy.first { !it }

        val now = System.currentTimeMillis()
        val lastForeground = store?.lastForegroundTime() ?: 0L
        val online = isOnline(context)
        store?.markForeground(now)

        if (lastForeground > 0L && now - lastForeground > idleLimitMillis) {
            val message = if (online) SessionMessages.IDLE else SessionMessages.IDLE_OFFLINE
            emitEvent(SessionEvent.SignOutRequested(SessionSignOutRequest(message, online)))
            return
        }

        if (!online || store?.shouldCheckProfile(now) != true) return
        val userId = auth.currentUserOrNull()?.id ?: return
        val profile = try {
            profileRepository?.getMyProfile(userId)
        } catch (e: Exception) {
            null
        } ?: return

        emitEvent(
            if (profile.isActive) {
                SessionEvent.ProfileUpdated(profile)
            } else {
                SessionEvent.SignOutRequested(SessionSignOutRequest(SessionMessages.INACTIVE, true))
            }
        )
    }
}
