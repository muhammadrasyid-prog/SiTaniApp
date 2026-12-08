package com.example.sitani.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KepentinganUmumViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: KepentinganUmumRepository
    private val profileDao: ProfileDao

    init {
        val db = AppDatabase.getDatabase(application)
        repository = KepentinganUmumRepository(db.kepentinganUmumDao())
        profileDao = db.profileDao()
    }

    val allKepentingan: StateFlow<List<KepentinganUmumEntity>> = repository.allKepentingan
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val suggestedKategori: StateFlow<List<String>> = repository.suggestedKategori
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val creatorNames: StateFlow<Map<String, String>> = profileDao.getAll()
        .map { list -> list.associate { it.id to (it.nama ?: "-") } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    fun saveKepentinganUmum(
        id: String?,
        tanggal: String,
        kategoriKegiatan: String,
        deskripsi: String?,
        jumlah: Long,
        buktiFotoUrl: String?,
        buktiFotoLokal: String?
    ) {
        viewModelScope.launch {
            repository.save(
                id = id,
                tanggal = tanggal,
                kategoriKegiatan = kategoriKegiatan,
                deskripsi = deskripsi,
                jumlah = jumlah,
                buktiFotoUrl = buktiFotoUrl,
                buktiFotoLokal = buktiFotoLokal
            )
        }
    }

    fun deleteKepentinganUmum(id: String) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }
}
