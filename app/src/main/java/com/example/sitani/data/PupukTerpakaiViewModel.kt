package com.example.sitani.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PupukTerpakaiViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: PupukTerpakaiRepository
    private val masukRepository: PupukMasukRepository
    private val profileDao: ProfileDao

    init {
        val db = AppDatabase.getDatabase(application)
        repository = PupukTerpakaiRepository(db.pupukTerpakaiDao())
        masukRepository = PupukMasukRepository(db.pupukMasukDao())
        profileDao = db.profileDao()
    }

    val allPupukTerpakai: StateFlow<List<PupukTerpakaiEntity>> = repository.allPupukTerpakai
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

    val stokPupuk: StateFlow<List<StokPupuk>> = repository.stokPupuk
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /** Nama pupuk yang pernah dicatat pada Pupuk Masuk, sumber dropdown nama. */
    val namaPupukOptions: StateFlow<List<String>> = masukRepository.distinctNamaPupuk
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /** Satuan yang dipakai untuk nama pupuk tertentu, sumber dropdown satuan. */
    fun satuanOptions(namaPupuk: String): Flow<List<String>> {
        if (namaPupuk.isBlank()) return flowOf(emptyList())
        return masukRepository.distinctSatuanUntukPupuk(namaPupuk)
    }

    fun savePupukTerpakai(
        id: String?,
        tanggalPakai: String,
        namaPupuk: String,
        kuantitas: Double,
        satuan: String,
        tujuanPakai: String?,
        keterangan: String?,
        buktiFotoUrl: String?,
        buktiFotoLokal: String?
    ) {
        viewModelScope.launch {
            repository.save(
                id = id,
                tanggalPakai = tanggalPakai,
                namaPupuk = namaPupuk,
                kuantitas = kuantitas,
                satuan = satuan,
                tujuanPakai = tujuanPakai,
                keterangan = keterangan,
                buktiFotoUrl = buktiFotoUrl,
                buktiFotoLokal = buktiFotoLokal
            )
        }
    }

    fun deletePupukTerpakai(id: String) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }
}
