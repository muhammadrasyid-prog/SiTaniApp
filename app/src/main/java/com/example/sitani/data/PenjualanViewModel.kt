package com.example.sitani.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PenjualanViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: PenjualanRepository
    private val profileDao: ProfileDao

    init {
        val db = AppDatabase.getDatabase(application) // db = instance database lokal Room
        repository = PenjualanRepository(db.penjualanPanenDao()) // Menghubungkan DAO penjualan ke repository
        profileDao = db.profileDao() // DAO profil untuk menampilkan nama pencatat transaksi
    }

    // Mengubah Flow Room menjadi StateFlow agar UI daftar selalu mendapat data terbaru
    val allPenjualan: StateFlow<List<PenjualanPanenEntity>> = repository.allPenjualan
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Daftar saran jenis tanaman dari riwayat input sebelumnya
    val suggestedTanaman: StateFlow<List<String>> = repository.suggestedTanaman
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Peta ID user ke nama lengkap (it.id -> it.nama) untuk label pembuat catatan di daftar
    val creatorNames: StateFlow<Map<String, String>> = profileDao.getAll()
        .map { list -> list.associate { it.id to (it.nama ?: "-") } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    // Menyimpan atau memperbarui transaksi penjualan di coroutine background
    fun savePenjualan(
        id: String?,
        tanggalJual: String,
        jenisTanaman: String,
        volumeKg: Double,
        hargaPerKg: Long,
        namaPembeli: String?,
        keterangan: String?,
        buktiFotoUrl: String?,
        buktiFotoLokal: String?
    ) {
        viewModelScope.launch {
            repository.save(
                id = id,
                tanggalJual = tanggalJual,
                jenisTanaman = jenisTanaman,
                volumeKg = volumeKg,
                hargaPerKg = hargaPerKg,
                namaPembeli = namaPembeli,
                keterangan = keterangan,
                buktiFotoUrl = buktiFotoUrl,
                buktiFotoLokal = buktiFotoLokal
            )
        }
    }

    fun deletePenjualan(id: String) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }
}
