package com.example.sitani.data

import android.app.Application
import com.example.sitani.SessionGuard
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SyncViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val syncRepository = SyncRepository(application)
    private val syncSettings = SyncSettings(application)

    val unsyncedCount: StateFlow<Int> = combine(
        db.penjualanPanenDao().getUnsyncedCount(),
        db.perawatanLahanDao().getUnsyncedCount(),
        db.kepentinganUmumDao().getUnsyncedCount(),
        db.pupukMasukDao().getUnsyncedCount(),
        db.pupukTerpakaiDao().getUnsyncedCount()
    ) { penjualan, perawatan, kepentingan, masuk, terpakai ->
        penjualan + perawatan + kepentingan + masuk + terpakai
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    private val _isSyncing = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing

    private val _syncMessage = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage

    init {
        syncAll(isAutomatic = true)
    }

    fun syncAll(isAutomatic: Boolean = false) {
        viewModelScope.launch {
            if (!isAutomatic) {
                _isSyncing.value = true
                _syncMessage.value = null
            }
            SessionGuard.syncStarted()

            try {
                val result = syncRepository.syncAll()
                val msg = when (result) {
                    is SyncResult.Berhasil -> {
                        val dasar = "Terkirim ${result.jumlahTerkirim}, diterima ${result.jumlahDiterima}, foto naik ${result.fotoNaik}, foto turun ${result.fotoTurun}"
                        if (result.galatPerTabel.isEmpty()) {
                            dasar
                        } else {
                            val galat = result.galatPerTabel.entries.joinToString("; ") { "${it.key}: ${it.value}" }
                            "$dasar. Sebagian gagal ($galat)"
                        }
                    }
                    is SyncResult.TidakAdaKoneksi -> if (isAutomatic) null else "Gagal: Tidak ada koneksi internet"
                    is SyncResult.BelumLogin -> if (isAutomatic) null else "Gagal: Pengguna belum login"
                    is SyncResult.Gagal -> if (isAutomatic) null else "Gagal: ${result.pesan}"
                }

                if (result is SyncResult.Berhasil) {
                    syncSettings.lastSyncTime = System.currentTimeMillis()
                    syncSettings.failedCount = result.galatPerTabel.size
                    syncSettings.lastReceivedCount = result.jumlahDiterima
                    syncSettings.lastPhotoCount = result.fotoNaik + result.fotoTurun
                } else if (result is SyncResult.Gagal || result is SyncResult.TidakAdaKoneksi) {
                    if (unsyncedCount.value > 0) {
                        syncSettings.failedCount = unsyncedCount.value
                    }
                }
                if (msg != null) {
                    syncSettings.lastSyncResult = msg
                }

                if (!isAutomatic || msg != null) {
                    _syncMessage.value = msg
                }
            } finally {
                SessionGuard.syncFinished()
                if (!isAutomatic) {
                    _isSyncing.value = false
                }
            }
        }
    }
}
