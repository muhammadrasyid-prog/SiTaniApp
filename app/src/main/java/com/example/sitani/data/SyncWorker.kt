package com.example.sitani.data

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.sitani.SessionGuard
import com.example.sitani.SupabaseProvider
import io.github.jan.supabase.auth.auth

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.d("Sync", "SyncWorker dimulai (terjadwal)")
        
        val syncSettings = SyncSettings(applicationContext)
        val auth = SupabaseProvider.client.auth

        try {
            auth.awaitInitialization()
            val session = auth.currentSessionOrNull()
            if (session == null) {
                Log.d("Sync", "SyncWorker selesai: pengguna belum login")
                syncSettings.lastSyncTime = System.currentTimeMillis()
                syncSettings.lastSyncResult = "Belum login"
                SyncScheduler.schedule(applicationContext)
                return Result.success()
            }
        } catch (e: Exception) {
            Log.e("Sync", "SyncWorker error saat cek auth", e)
            syncSettings.lastSyncTime = System.currentTimeMillis()
            syncSettings.lastSyncResult = "Error auth"
            SyncScheduler.schedule(applicationContext)
            return Result.success()
        }

        val syncRepository = SyncRepository(applicationContext)
        SessionGuard.syncStarted()
        val result = try {
            syncRepository.syncAll()
        } finally {
            SessionGuard.syncFinished()
        }

        val resultText = when (result) {
            is SyncResult.Berhasil -> {
                if (result.galatPerTabel.isEmpty()) {
                    "Sukses (↑${result.jumlahTerkirim} ↓${result.jumlahDiterima})"
                } else {
                    "Sebagian gagal"
                }
            }
            is SyncResult.TidakAdaKoneksi -> "Tidak ada koneksi"
            is SyncResult.BelumLogin -> "Belum login"
            is SyncResult.Gagal -> "Gagal: ${result.pesan}"
        }

        syncSettings.lastSyncTime = System.currentTimeMillis()
        syncSettings.lastSyncResult = resultText
        if (result is SyncResult.Berhasil) {
            syncSettings.failedCount = result.galatPerTabel.size
            syncSettings.lastReceivedCount = result.jumlahDiterima
            syncSettings.lastPhotoCount = result.fotoNaik + result.fotoTurun
        }

        Log.d("Sync", "SyncWorker selesai: $resultText")

        SyncScheduler.schedule(applicationContext)

        return Result.success()
    }
}
