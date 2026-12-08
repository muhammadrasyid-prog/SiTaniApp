package com.example.sitani.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import java.util.Calendar

internal fun matchesYearOrMonth(tanggal: String, yearly: Boolean, year: Int, month: Int): Boolean {
    val parts = tanggal.split("-")
    if (parts.size < 2) return false
    val itemYear = parts[0].toIntOrNull() ?: return false
    val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: return false
    return if (yearly) itemYear == year else (itemYear == year && itemMonth == month)
}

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

        val filteredPenjualan = penjualan.filter { matchesYearOrMonth(it.tanggalJual, yearly, year, month) }
        val filteredPenjualanPrev = penjualan.filter { matchesYearOrMonth(it.tanggalJual, yearly, prevYear, prevMonth) }
        val filteredPerawatan = perawatan.filter { matchesYearOrMonth(it.tanggal, yearly, year, month) }
        val filteredPerawatanPrev = perawatan.filter { matchesYearOrMonth(it.tanggal, yearly, prevYear, prevMonth) }
        val filteredKepentingan = kepentingan.filter { matchesYearOrMonth(it.tanggal, yearly, year, month) }
        val filteredKepentinganPrev = kepentingan.filter { matchesYearOrMonth(it.tanggal, yearly, prevYear, prevMonth) }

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

    val stokPupuk: StateFlow<List<DasborStokPupuk>> = pupukTerpakaiDao.getStokPupuk()
        .map { list ->
            list.sortedByDescending { it.stok }
                .take(4)
                .map { DasborStokPupuk(it.namaPupuk, it.stok, it.satuan) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
                    rute = "panen/form/${item.id}",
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
                    rute = "lahan/form/${item.id}",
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
                    rute = "kepentingan/form/${item.id}",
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
