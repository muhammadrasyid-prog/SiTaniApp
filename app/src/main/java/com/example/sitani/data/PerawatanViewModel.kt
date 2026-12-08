package com.example.sitani.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PerawatanViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: PerawatanLahanRepository
    private val profileDao: ProfileDao

    init {
        val db = AppDatabase.getDatabase(application)
        repository = PerawatanLahanRepository(db.perawatanLahanDao())
        profileDao = db.profileDao()
    }

    val allPerawatan: StateFlow<List<PerawatanLahanEntity>> = repository.allPerawatan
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

    fun savePerawatan(
        id: String?,
        tanggal: String,
        kategoriBiaya: String,
        deskripsi: String?,
        biaya: Long,
        buktiFotoUrl: String?,
        buktiFotoLokal: String?
    ) {
        viewModelScope.launch {
            repository.save(
                id = id,
                tanggal = tanggal,
                kategoriBiaya = kategoriBiaya,
                deskripsi = deskripsi,
                biaya = biaya,
                buktiFotoUrl = buktiFotoUrl,
                buktiFotoLokal = buktiFotoLokal
            )
        }
    }

    fun deletePerawatan(id: String) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }
}
