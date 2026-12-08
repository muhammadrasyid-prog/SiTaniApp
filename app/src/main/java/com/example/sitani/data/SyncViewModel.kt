package com.example.sitani.data

import android.app.Application // Konteks aplikasi untuk inisialisasi database dan pengaturan sinkronisasi
import com.example.sitani.SessionGuard // Penjaga sesi login saat sinkronisasi berjalan
import androidx.lifecycle.AndroidViewModel // ViewModel yang membawa referensi Application
import androidx.lifecycle.viewModelScope // Scope coroutine yang otomatis berhenti saat ViewModel dibersihkan
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// ViewModel (lapisan MVVM) yang menjadi jembatan antara UI Compose, Room DB, dan SyncRepository
class SyncViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application) // db = instance database lokal Room
    private val syncRepository = SyncRepository(application) // Menangani push/pull ke Supabase
    private val syncSettings = SyncSettings(application) // Menyimpan waktu & hasil sinkron terakhir di SharedPreferences

    // Menggabungkan jumlah data belum tersinkron dari kelima modul secara real-time
    val unsyncedCount: StateFlow<Int> = combine(
        db.penjualanPanenDao().getUnsyncedCount(),
        db.perawatanLahanDao().getUnsyncedCount(),
        db.kepentinganUmumDao().getUnsyncedCount(),
        db.pupukMasukDao().getUnsyncedCount(),
        db.pupukTerpakaiDao().getUnsyncedCount()
    ) { penjualan, perawatan, kepentingan, masuk, terpakai ->
        penjualan + perawatan + kepentingan + masuk + terpakai // Total antrean data yang belum naik ke server
    }.stateIn(
        scope = viewModelScope, // Tetap aktif selama ViewModel hidup
        started = SharingStarted.WhileSubscribed(5000), // Berhenti 5 detik setelah UI tidak mengamati
        initialValue = 0
    )

    private val _isSyncing = kotlinx.coroutines.flow.MutableStateFlow(false) // State internal penanda proses sync
    val isSyncing: StateFlow<Boolean> = _isSyncing // State read-only untuk loading UI

    private val _syncMessage = kotlinx.coroutines.flow.MutableStateFlow<String?>(null) // State internal pesan hasil sync
    val syncMessage: StateFlow<String?> = _syncMessage // State read-only untuk banner/snackbar pesan

    init {
        // Memicu sinkronisasi otomatis saat SyncViewModel dibuat (aplikasi dibuka)
        syncAll(isAutomatic = true)
    }

    fun syncAll(isAutomatic: Boolean = false) { // isAutomatic = true berarti jalan diam-diam tanpa spinner
        viewModelScope.launch {
            if (!isAutomatic) { // Jika dipicu manual oleh user, tampilkan indikator loading
                _isSyncing.value = true
                _syncMessage.value = null
            }
            SessionGuard.syncStarted() // Menahan auto-logout selama proses sinkronisasi berjalan

            try {
                val result = syncRepository.syncAll() // Menjalankan sinkronisasi semua tabel & foto ke Supabase
                val msg = when (result) { // msg = ringkasan pesan hasil sinkronisasi untuk UI
                    is SyncResult.Berhasil -> {
                        val dasar = "Terkirim ${result.jumlahTerkirim}, diterima ${result.jumlahDiterima}, foto naik ${result.fotoNaik}, foto turun ${result.fotoTurun}" // Ringkasan angka sync
                        if (result.galatPerTabel.isEmpty()) {
                            dasar
                        } else {
                            val galat = result.galatPerTabel.entries.joinToString("; ") { "${it.key}: ${it.value}" } // Gabungkan nama tabel (it.key) & error (it.value)
                            "$dasar. Sebagian gagal ($galat)"
                        }
                    }
                    is SyncResult.TidakAdaKoneksi -> if (isAutomatic) null else "Gagal: Tidak ada koneksi internet" // Saat otomatis, error koneksi disembunyikan
                    is SyncResult.BelumLogin -> if (isAutomatic) null else "Gagal: Pengguna belum login"
                    is SyncResult.Gagal -> if (isAutomatic) null else "Gagal: ${result.pesan}"
                }

                if (result is SyncResult.Berhasil) {
                    syncSettings.lastSyncTime = System.currentTimeMillis() // Catat waktu sync berhasil (epoch ms)
                    syncSettings.failedItemErrors = result.gagalPerItem // Simpan daftar ID item yang gagal dikirim
                    syncSettings.lastReceivedCount = result.jumlahDiterima
                    syncSettings.lastPhotoCount = result.fotoNaik + result.fotoTurun
                }
                if (msg != null) {
                    syncSettings.lastSyncResult = msg // Simpan teks status terakhir untuk ditampilkan di Pengaturan
                }

                if (!isAutomatic || msg != null) {
                    _syncMessage.value = msg
                }
            } finally {
                SessionGuard.syncFinished() // Melepas kunci sesi setelah sync selesai atau gagal
                if (!isAutomatic) {
                    _isSyncing.value = false
                }
            }
        }
    }
}
