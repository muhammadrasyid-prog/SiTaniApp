package com.example.sitani.data

import android.app.Application
import com.example.sitani.util.normalizeInput
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import java.util.Calendar

data class DasborPeriodStats(
    val totalPemasukan: Long,
    val totalPengeluaran: Long,
    val saldo: Long,
    val prevPeriodLabel: String = "vs periode lalu",
    val pemasukanChangePercent: Double = 0.0,
    val pengeluaranChangePercent: Double = 0.0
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
    val rute: String,
    val namaPembeli: String? = null,
    val createdAt: Long = 0L
)

class DasborViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val penjualanDao = db.penjualanPanenDao()
    private val perawatanDao = db.perawatanLahanDao()
    private val kepentinganDao = db.kepentinganUmumDao()
    private val pupukMasukDao = db.pupukMasukDao()
    private val pupukTerpakaiDao = db.pupukTerpakaiDao()

    private val _isYearly = MutableStateFlow(false)
    val isYearly: StateFlow<Boolean> = _isYearly.asStateFlow()

    private val _selectedCalendar = MutableStateFlow(Calendar.getInstance())
    val selectedCalendar: StateFlow<Calendar> = _selectedCalendar.asStateFlow()

    private val shortMonths = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")

    val periodLabel: StateFlow<String> = combine(_isYearly, _selectedCalendar) { yearly, cal ->
        val year = cal.get(Calendar.YEAR)
        if (yearly) {
            "$year"
        } else {
            val month = cal.get(Calendar.MONTH)
            "${shortMonths.getOrElse(month) { "" }} $year"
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

        // Previous period calculation
        val prevCal = cal.clone() as Calendar
        if (yearly) {
            prevCal.add(Calendar.YEAR, -1)
        } else {
            prevCal.add(Calendar.MONTH, -1)
        }
        val prevYear = prevCal.get(Calendar.YEAR)
        val prevMonth = prevCal.get(Calendar.MONTH)

        val prevLabelText = if (yearly) {
            "vs $prevYear"
        } else {
            "vs ${shortMonths.getOrElse(prevMonth) { "" }} $prevYear"
        }

        val filteredPenjualan = penjualan.filter { item ->
            val parts = item.tanggalJual.split("-")
            if (parts.size >= 2) {
                val itemYear = parts[0].toIntOrNull() ?: 0
                val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: 0
                if (yearly) itemYear == year else (itemYear == year && itemMonth == month)
            } else false
        }

        val filteredPenjualanPrev = penjualan.filter { item ->
            val parts = item.tanggalJual.split("-")
            if (parts.size >= 2) {
                val itemYear = parts[0].toIntOrNull() ?: 0
                val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: 0
                if (yearly) itemYear == prevYear else (itemYear == prevYear && itemMonth == prevMonth)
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

        val filteredPerawatanPrev = perawatan.filter { item ->
            val parts = item.tanggal.split("-")
            if (parts.size >= 2) {
                val itemYear = parts[0].toIntOrNull() ?: 0
                val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: 0
                if (yearly) itemYear == prevYear else (itemYear == prevYear && itemMonth == prevMonth)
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

        val filteredKepentinganPrev = kepentingan.filter { item ->
            val parts = item.tanggal.split("-")
            if (parts.size >= 2) {
                val itemYear = parts[0].toIntOrNull() ?: 0
                val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: 0
                if (yearly) itemYear == prevYear else (itemYear == prevYear && itemMonth == prevMonth)
            } else false
        }

        val pemasukan = filteredPenjualan.sumOf { it.totalHarga }
        val pengeluaran = filteredPerawatan.sumOf { it.biaya } + filteredKepentingan.sumOf { it.jumlah }
        val saldo = pemasukan - pengeluaran

        val pemasukanPrev = filteredPenjualanPrev.sumOf { it.totalHarga }
        val pengeluaranPrev = filteredPerawatanPrev.sumOf { it.biaya } + filteredKepentinganPrev.sumOf { it.jumlah }

        val pemChange = if (pemasukanPrev > 0) {
            ((pemasukan - pemasukanPrev).toDouble() / pemasukanPrev) * 100.0
        } else if (pemasukan > 0) 100.0 else 0.0

        val pengChange = if (pengeluaranPrev > 0) {
            ((pengeluaran - pengeluaranPrev).toDouble() / pengeluaranPrev) * 100.0
        } else if (pengeluaran > 0) 100.0 else 0.0

        DasborPeriodStats(
            totalPemasukan = pemasukan,
            totalPengeluaran = pengeluaran,
            saldo = saldo,
            prevPeriodLabel = prevLabelText,
            pemasukanChangePercent = pemChange,
            pengeluaranChangePercent = pengChange
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DasborPeriodStats(0, 0, 0))

    val stokPupuk: StateFlow<List<DasborStokPupuk>> = combine(
        pupukMasukDao.getAllActive(),
        pupukTerpakaiDao.getAllActive()
    ) { masuk, terpakai ->
        val stokMap = mutableMapOf<Pair<String, String>, Double>()

        masuk.forEach { item ->
            val key = Pair(item.namaPupuk.normalizeInput().lowercase(), item.satuan.normalizeInput().lowercase())
            stokMap[key] = (stokMap[key] ?: 0.0) + item.kuantitas
        }

        terpakai.forEach { item ->
            val key = Pair(item.namaPupuk.normalizeInput().lowercase(), item.satuan.normalizeInput().lowercase())
            stokMap[key] = (stokMap[key] ?: 0.0) - item.kuantitas
        }

        val namaMap = mutableMapOf<Pair<String, String>, Pair<String, String>>()
        masuk.forEach { item ->
            val keyNorm = Pair(item.namaPupuk.normalizeInput().lowercase(), item.satuan.normalizeInput().lowercase())
            if (!namaMap.containsKey(keyNorm)) {
                namaMap[keyNorm] = Pair(item.namaPupuk.normalizeInput(), item.satuan.normalizeInput())
            }
        }

        stokMap.map { (keyNorm, stok) ->
            val (nama, satuan) = namaMap[keyNorm] ?: Pair(keyNorm.first.normalizeInput(), keyNorm.second.normalizeInput())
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
                    rute = "panen/detail/${item.id}",
                    namaPembeli = item.namaPembeli,
                    createdAt = item.createdAt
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
                    rute = "lahan/detail/${item.id}",
                    createdAt = item.createdAt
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
                    rute = "kepentingan/detail/${item.id}",
                    createdAt = item.createdAt
                )
            )
        }

        transactions.sortedWith(
            compareByDescending<DasborTransaksi> { it.tanggal }
                .thenByDescending { it.createdAt }
        ).take(5)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setPeriodType(yearly: Boolean) {
        _isYearly.value = yearly
    }

    fun adjustPeriod(forward: Boolean) {
        val cal = _selectedCalendar.value.clone() as Calendar
        val currentCal = Calendar.getInstance()

        if (forward) {
            val checkCal = cal.clone() as Calendar
            if (_isYearly.value) {
                checkCal.add(Calendar.YEAR, 1)
                if (checkCal.get(Calendar.YEAR) > currentCal.get(Calendar.YEAR)) return
            } else {
                checkCal.add(Calendar.MONTH, 1)
                if (checkCal.get(Calendar.YEAR) > currentCal.get(Calendar.YEAR) ||
                    (checkCal.get(Calendar.YEAR) == currentCal.get(Calendar.YEAR) && checkCal.get(Calendar.MONTH) > currentCal.get(Calendar.MONTH))) return
            }
            _selectedCalendar.value = checkCal
        } else {
            if (_isYearly.value) {
                cal.add(Calendar.YEAR, -1)
            } else {
                cal.add(Calendar.MONTH, -1)
            }
            _selectedCalendar.value = cal
        }
    }
}
