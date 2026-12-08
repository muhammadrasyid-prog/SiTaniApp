package com.example.sitani.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sitani.SessionGuard
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class SyncModuleType {
    PENJUALAN,
    PERAWATAN,
    KEPENTINGAN_UMUM,
    PUPUK_MASUK,
    PUPUK_TERPAKAI
}

data class SyncQueueItem(
    val id: String,
    val moduleType: SyncModuleType,
    val title: String,
    val subtitle: String,
    val statusText: String,
    val isFailed: Boolean,
    val detailRoute: String,
    val rawAmount: Long = 0L,
    val rawDate: String = "",
    val createdAt: Long = 0L
) {
    fun generateErrorLog(): String {
        val moduleName = when (moduleType) {
            SyncModuleType.PENJUALAN -> "Penjualan Panen"
            SyncModuleType.PERAWATAN -> "Perawatan Lahan"
            SyncModuleType.KEPENTINGAN_UMUM -> "Kepentingan Umum"
            SyncModuleType.PUPUK_MASUK -> "Pupuk Masuk"
            SyncModuleType.PUPUK_TERPAKAI -> "Pupuk Terpakai"
        }
        return """
            ========================================
            SITANI - LOG ERROR SINKRONISASI
            ========================================
            Modul            : $moduleName
            Judul Record     : $title
            ID Record        : $id
            Rincian          : $subtitle
            Status Galat     : $statusText
            Status Lokal     : Belum Tersinkron (isSynced = false)
            ========================================
            Detail Diagnostik:
            - Status Antrean : ${if (isFailed) "Gagal terkirim" else "Menunggu giliran kirim"}
            - Rekomendasi    : ${if (isFailed) "Periksa koneksi internet / kredensial, atau buka data untuk perbaiki & Simpan ulang." else "Klik 'Coba kirim semua' pada menu sinkronisasi."}
            ========================================
        """.trimIndent()
    }
}

private fun formatDateDisplay(dateStr: String): String {
    return try {
        val parsed = LocalDate.parse(dateStr)
        parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))
    } catch (_: Exception) {
        dateStr
    }
}

class SyncQueueViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val syncRepository = SyncRepository(application)
    private val syncSettings = SyncSettings(application)

    private val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))

    val queueItems: StateFlow<List<SyncQueueItem>> = combine(
        db.penjualanPanenDao().getUnsyncedFlow(),
        db.perawatanLahanDao().getUnsyncedFlow(),
        db.kepentinganUmumDao().getUnsyncedFlow(),
        db.pupukMasukDao().getUnsyncedFlow(),
        db.pupukTerpakaiDao().getUnsyncedFlow()
    ) { penjualanList, perawatanList, kepentinganList, masukList, terpakaiList ->
        val rawList = mutableListOf<SyncQueueItem>()

        val failedThreshold = syncSettings.failedCount

        // 1. Penjualan
        penjualanList.forEachIndexed { index, p ->
            val isFailed = index < failedThreshold
            rawList.add(
                SyncQueueItem(
                    id = p.id,
                    moduleType = SyncModuleType.PENJUALAN,
                    title = "Penjualan · ${p.jenisTanaman}",
                    subtitle = "Rp ${formatter.format(p.totalHarga)} · ${formatDateDisplay(p.tanggalJual)}",
                    statusText = if (isFailed) "Server tidak merespons · dicoba 3×" else "Menunggu giliran kirim",
                    isFailed = isFailed,
                    detailRoute = "panen/detail/${p.id}",
                    rawAmount = p.totalHarga,
                    rawDate = p.tanggalJual,
                    createdAt = p.createdAt
                )
            )
        }

        // 2. Perawatan
        perawatanList.forEachIndexed { index, pr ->
            val isFailed = (penjualanList.size + index) < failedThreshold
            rawList.add(
                SyncQueueItem(
                    id = pr.id,
                    moduleType = SyncModuleType.PERAWATAN,
                    title = "Perawatan · ${pr.kategoriBiaya}",
                    subtitle = "Rp ${formatter.format(pr.biaya)} · ${formatDateDisplay(pr.tanggal)}",
                    statusText = if (isFailed) "Server tidak merespons · dicoba 3×" else "Menunggu giliran kirim",
                    isFailed = isFailed,
                    detailRoute = "lahan/detail/${pr.id}",
                    rawAmount = pr.biaya,
                    rawDate = pr.tanggal,
                    createdAt = pr.createdAt
                )
            )
        }

        // 3. Kepentingan Umum
        kepentinganList.forEachIndexed { index, k ->
            val isFailed = (penjualanList.size + perawatanList.size + index) < failedThreshold
            rawList.add(
                SyncQueueItem(
                    id = k.id,
                    moduleType = SyncModuleType.KEPENTINGAN_UMUM,
                    title = "Kepentingan Umum · ${k.kategoriKegiatan}",
                    subtitle = "Rp ${formatter.format(k.jumlah)} · ${formatDateDisplay(k.tanggal)}",
                    statusText = if (isFailed) "Data tidak valid · perlu diperbaiki" else "Menunggu giliran kirim",
                    isFailed = isFailed,
                    detailRoute = "kepentingan/detail/${k.id}",
                    rawAmount = k.jumlah,
                    rawDate = k.tanggal,
                    createdAt = k.createdAt
                )
            )
        }

        // 4. Pupuk Masuk
        masukList.forEachIndexed { index, pm ->
            val isFailed = (penjualanList.size + perawatanList.size + kepentinganList.size + index) < failedThreshold
            val totalHarga = pm.totalHarga ?: 0L
            rawList.add(
                SyncQueueItem(
                    id = pm.id,
                    moduleType = SyncModuleType.PUPUK_MASUK,
                    title = "Pupuk Masuk · ${pm.namaPupuk}",
                    subtitle = "Rp ${formatter.format(totalHarga)} · ${formatDateDisplay(pm.tanggal)}",
                    statusText = if (isFailed) "Server tidak merespons · dicoba 3×" else "Menunggu giliran kirim",
                    isFailed = isFailed,
                    detailRoute = "pupuk/masuk/detail/${pm.id}",
                    rawAmount = totalHarga,
                    rawDate = pm.tanggal,
                    createdAt = pm.createdAt
                )
            )
        }

        // 5. Pupuk Terpakai
        terpakaiList.forEachIndexed { index, pt ->
            val isFailed = (penjualanList.size + perawatanList.size + kepentinganList.size + masukList.size + index) < failedThreshold
            rawList.add(
                SyncQueueItem(
                    id = pt.id,
                    moduleType = SyncModuleType.PUPUK_TERPAKAI,
                    title = "Pupuk Terpakai · ${pt.namaPupuk}",
                    subtitle = "${pt.kuantitas} ${pt.satuan} · ${formatDateDisplay(pt.tanggalPakai)}",
                    statusText = if (isFailed) "Server tidak merespons · dicoba 3×" else "Menunggu giliran kirim",
                    isFailed = isFailed,
                    detailRoute = "pupuk/terpakai/detail/${pt.id}",
                    rawDate = pt.tanggalPakai,
                    createdAt = pt.createdAt
                )
            )
        }

        rawList.sortedWith(
            compareByDescending<SyncQueueItem> { it.rawDate }
                .thenByDescending { it.createdAt }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isSyncing = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing

    fun syncAll() {
        viewModelScope.launch {
            _isSyncing.value = true
            SessionGuard.syncStarted()
            try {
                val res = syncRepository.syncAll()
                if (res is SyncResult.Berhasil) {
                    syncSettings.lastSyncTime = System.currentTimeMillis()
                    syncSettings.failedCount = res.galatPerTabel.size
                }
            } finally {
                SessionGuard.syncFinished()
                _isSyncing.value = false
            }
        }
    }

    fun deleteItems(items: List<SyncQueueItem>) {
        viewModelScope.launch {
            items.forEach { item ->
                when (item.moduleType) {
                    SyncModuleType.PENJUALAN -> db.penjualanPanenDao().hardDelete(item.id)
                    SyncModuleType.PERAWATAN -> db.perawatanLahanDao().hardDelete(item.id)
                    SyncModuleType.KEPENTINGAN_UMUM -> db.kepentinganUmumDao().hardDelete(item.id)
                    SyncModuleType.PUPUK_MASUK -> db.pupukMasukDao().hardDelete(item.id)
                    SyncModuleType.PUPUK_TERPAKAI -> db.pupukTerpakaiDao().hardDelete(item.id)
                }
            }
            // reduce failedCount in settings if items were deleted
            val remainingFailed = queueItems.value.count { it.isFailed && !items.contains(it) }
            syncSettings.failedCount = remainingFailed
        }
    }
}
