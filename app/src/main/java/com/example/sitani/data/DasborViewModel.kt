package com.example.sitani.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import java.util.Calendar

data class DasborPeriodStats(
    val totalPemasukan: Long,
    val totalPengeluaran: Long,
    val saldo: Long
)

data class DasborStokPupuk(
    val namaPupuk: String,
    val stok: Double,
    val satuan: String
)

data class DasborTransaksi(
    val id: String,
    val modul: String,
    val judul: String,
    val tanggal: String,
    val jumlah: Long,
    val isPemasukan: Boolean,
    val isSynced: Boolean,
    val rute: String
)

class DasborViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val penjualanDao = db.penjualanPanenDao()
    private val perawatanDao = db.perawatanLahanDao()
    private val kepentinganDao = db.kepentinganUmumDao()
    private val pupukMasukDao = db.pupukMasukDao()
    private val pupukTerpakaiDao = db.pupukTerpakaiDao()

    private val _isYearly = MutableStateFlow(true)
    val isYearly: StateFlow<Boolean> = _isYearly.asStateFlow()

    private val _selectedCalendar = MutableStateFlow(Calendar.getInstance())
    val selectedCalendar: StateFlow<Calendar> = _selectedCalendar.asStateFlow()

    val periodLabel: StateFlow<String> = combine(_isYearly, _selectedCalendar) { yearly, cal ->
        val year = cal.get(Calendar.YEAR)
        if (yearly) {
            "$year"
        } else {
            val months = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
            val month = cal.get(Calendar.MONTH)
            "${months.getOrElse(month) { "" }} $year"
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val periodStats: StateFlow<DasborPeriodStats> = combine(
        _isYearly,
        _selectedCalendar,
        penjualanDao.getAllActive(),
        perawatanDao.getAllActive(),
        kepentinganDao.getAllActive()
    ) { yearly, cal, penjualan, perawatan, kepentingan ->
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)

        val filteredPenjualan = penjualan.filter { item ->
            val parts = item.tanggalJual.split("-")
            if (parts.size >= 2) {
                val itemYear = parts[0].toIntOrNull() ?: 0
                val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: 0
                if (yearly) itemYear == year else (itemYear == year && itemMonth == month)
            } else false
        }

        val filteredPerawatan = perawatan.filter { item ->
            val parts = item.tanggal.split("-")
            if (parts.size >= 2) {
                val itemYear = parts[0].toIntOrNull() ?: 0
                val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: 0
                if (yearly) itemYear == year else (itemYear == year && itemMonth == month)
            } else false
        }

        val filteredKepentingan = kepentingan.filter { item ->
            val parts = item.tanggal.split("-")
            if (parts.size >= 2) {
                val itemYear = parts[0].toIntOrNull() ?: 0
                val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: 0
                if (yearly) itemYear == year else (itemYear == year && itemMonth == month)
            } else false
        }

        val pemasukan = filteredPenjualan.sumOf { it.totalHarga }
        val pengeluaran = filteredPerawatan.sumOf { it.biaya } + filteredKepentingan.sumOf { it.jumlah }
        val saldo = pemasukan - pengeluaran

        DasborPeriodStats(pemasukan, pengeluaran, saldo)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DasborPeriodStats(0, 0, 0))

    val stokPupuk: StateFlow<List<DasborStokPupuk>> = combine(
        pupukMasukDao.getAllActive(),
        pupukTerpakaiDao.getAllActive()
    ) { masuk, terpakai ->
        val stokMap = mutableMapOf<Pair<String, String>, Double>()

        masuk.forEach { item ->
            val key = Pair(item.namaPupuk.trim().lowercase(), item.satuan.trim().lowercase())
            stokMap[key] = (stokMap[key] ?: 0.0) + item.kuantitas
        }

        terpakai.forEach { item ->
            val key = Pair(item.namaPupuk.trim().lowercase(), item.satuan.trim().lowercase())
            stokMap[key] = (stokMap[key] ?: 0.0) - item.kuantitas
        }

        val namaMap = mutableMapOf<Pair<String, String>, Pair<String, String>>()
        masuk.forEach { item ->
            val keyNorm = Pair(item.namaPupuk.trim().lowercase(), item.satuan.trim().lowercase())
            if (!namaMap.containsKey(keyNorm)) {
                namaMap[keyNorm] = Pair(item.namaPupuk, item.satuan)
            }
        }

        stokMap.map { (keyNorm, stok) ->
            val (nama, satuan) = namaMap[keyNorm] ?: Pair(keyNorm.first, keyNorm.second)
            DasborStokPupuk(nama, stok, satuan)
        }.sortedByDescending { it.stok }.take(4)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTransactions: StateFlow<List<DasborTransaksi>> = combine(
        penjualanDao.getAllActive(),
        perawatanDao.getAllActive(),
        kepentinganDao.getAllActive()
    ) { penjualan, perawatan, kepentingan ->
        val transactions = mutableListOf<DasborTransaksi>()

        penjualan.forEach { item ->
            transactions.add(
                DasborTransaksi(
                    id = item.id,
                    modul = "Penjualan",
                    judul = item.jenisTanaman,
                    tanggal = item.tanggalJual,
                    jumlah = item.totalHarga,
                    isPemasukan = true,
                    isSynced = item.isSynced,
                    rute = "panen/form/${item.id}"
                )
            )
        }

        perawatan.forEach { item ->
            transactions.add(
                DasborTransaksi(
                    id = item.id,
                    modul = "Perawatan",
                    judul = item.kategoriBiaya,
                    tanggal = item.tanggal,
                    jumlah = item.biaya,
                    isPemasukan = false,
                    isSynced = item.isSynced,
                    rute = "lahan/form/${item.id}"
                )
            )
        }

        kepentingan.forEach { item ->
            transactions.add(
                DasborTransaksi(
                    id = item.id,
                    modul = "Kepentingan Umum",
                    judul = item.kategoriKegiatan,
                    tanggal = item.tanggal,
                    jumlah = item.jumlah,
                    isPemasukan = false,
                    isSynced = item.isSynced,
                    rute = "kepentingan/form/${item.id}"
                )
            )
        }

        transactions.sortedWith(compareByDescending<DasborTransaksi> { it.tanggal }.thenByDescending { it.id }).take(5)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setPeriodType(yearly: Boolean) {
        _isYearly.value = yearly
    }

    fun adjustPeriod(forward: Boolean) {
        val cal = _selectedCalendar.value.clone() as Calendar
        if (_isYearly.value) {
            cal.add(Calendar.YEAR, if (forward) 1 else -1)
        } else {
            cal.add(Calendar.MONTH, if (forward) 1 else -1)
        }
        _selectedCalendar.value = cal
    }
}
