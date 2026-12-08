package com.example.sitani

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider // Membagikan URI berkas CSV ke aplikasi lain lewat Intent
import com.example.sitani.data.* // Mengakses DAO Room untuk membaca data tiap modul yang diekspor
import com.example.sitani.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

enum class ExportModule {
    REKAP_KEUANGAN,
    PENJUALAN_PANEN,
    PERAWATAN_LAHAN,
    KEPENTINGAN_UMUM,
    PUPUK_MASUK,
    PUPUK_TERPAKAI
}

enum class PeriodType {
    MONTH, YEAR, ALL
}

// Layar pemilihan modul dan periode untuk mengekspor data lokal ke berkas CSV
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    val scope = rememberCoroutineScope()
    
    var selectedModule by remember { mutableStateOf(ExportModule.REKAP_KEUANGAN) }
    var periodType by remember { mutableStateOf(PeriodType.MONTH) }
    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }
    var rowCount by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    var expandedModule by remember { mutableStateOf(false) }

    val moduleLabels = mapOf(
        ExportModule.REKAP_KEUANGAN to "Rekap Keuangan",
        ExportModule.PENJUALAN_PANEN to "Penjualan Panen",
        ExportModule.PERAWATAN_LAHAN to "Perawatan Lahan",
        ExportModule.KEPENTINGAN_UMUM to "Kepentingan Umum",
        ExportModule.PUPUK_MASUK to "Pupuk Masuk",
        ExportModule.PUPUK_TERPAKAI to "Pupuk Terpakai"
    )

    val periodSummaryLabel = remember(periodType, selectedCalendar) {
        val y = selectedCalendar.get(Calendar.YEAR)
        when (periodType) {
            PeriodType.ALL -> "Semua"
            PeriodType.YEAR -> "$y"
            PeriodType.MONTH -> {
                val months = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
                val m = selectedCalendar.get(Calendar.MONTH)
                "${months.getOrElse(m) { "" }} $y"
            }
        }
    }

    LaunchedEffect(selectedModule, periodType, selectedCalendar) {
        withContext(Dispatchers.IO) {
            val count = calculateRowCount(db, selectedModule, periodType, selectedCalendar)
            rowCount = count
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Appbar Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color(0xFF14231A),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Text(
                text = "Export Data",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF14231A),
                lineHeight = 28.sp,
                modifier = Modifier.weight(1f)
            )
        }

        // Body Content Scrollable
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Pilih modul dan periode, lalu unduh sebagai file CSV.",
                fontSize = 15.sp,
                color = Color(0xFF5B6659),
                lineHeight = 22.sp
            )

            // Modul Dropdown
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Modul",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF14231A)
                )

                ExposedDropdownMenuBox(
                    expanded = expandedModule,
                    onExpandedChange = { expandedModule = !expandedModule },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .menuAnchor()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = moduleLabels[selectedModule] ?: "",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF14231A)
                            )
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedModule)
                        }
                    }

                    ExposedDropdownMenu(
                        expanded = expandedModule,
                        onDismissRequest = { expandedModule = false }
                    ) {
                        ExportModule.entries.forEach { module ->
                            DropdownMenuItem(
                                text = { Text(moduleLabels[module] ?: "", fontSize = 15.sp) },
                                onClick = {
                                    selectedModule = module
                                    expandedModule = false
                                }
                            )
                        }
                    }
                }
            }

            // Periode Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Periode",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF14231A)
                    )

                    // Segmented Control (Bulan / Tahun / Semua)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(
                                PeriodType.MONTH to "Bulan",
                                PeriodType.YEAR to "Tahun",
                                PeriodType.ALL to "Semua"
                            ).forEach { (pType, label) ->
                                val isSelected = periodType == pType
                                Surface(
                                    onClick = { periodType = pType },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) Color(0xFF2D7A4F) else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) Color(0xFFF5F3EA) else Color(0xFF5B6659)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Stepper: ‹ 2026 ›
                    if (periodType != PeriodType.ALL) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val cal = selectedCalendar.clone() as Calendar
                                    if (periodType == PeriodType.YEAR) cal.add(Calendar.YEAR, -1) else cal.add(Calendar.MONTH, -1)
                                    selectedCalendar = cal
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowLeft,
                                    contentDescription = "Sebelumnya",
                                    tint = Color(0xFF14231A)
                                )
                            }

                            Text(
                                text = periodSummaryLabel,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF14231A),
                                lineHeight = 26.sp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            IconButton(
                                onClick = {
                                    val cal = selectedCalendar.clone() as Calendar
                                    if (periodType == PeriodType.YEAR) cal.add(Calendar.YEAR, 1) else cal.add(Calendar.MONTH, 1)
                                    selectedCalendar = cal
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowRight,
                                    contentDescription = "Berikutnya",
                                    tint = Color(0xFF14231A)
                                )
                            }
                        }
                    }
                }
            }

            // Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFE4F1E8),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = Color(0xFF2D7A4F),
                        modifier = Modifier.size(28.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "$rowCount baris data siap diekspor",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF14231A),
                            lineHeight = 20.sp
                        )
                        Text(
                            text = "${moduleLabels[selectedModule]} · $periodSummaryLabel · CSV",
                            fontSize = 13.sp,
                            color = Color(0xFF5B6659),
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
        }

        // Bottom Actions Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE3E9E5))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp)
            ) {
                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        scope.launch(Dispatchers.IO) {
                            try {
                                val file = generateAndShareCSV(context, db, selectedModule, periodType, selectedCalendar)
                                withContext(Dispatchers.Main) {
                                    isLoading = false
                                    shareFile(context, file)
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    isLoading = false
                                    errorMessage = "Gagal membuat CSV: ${e.message}"
                                }
                            }
                        }
                    },
                    enabled = rowCount > 0 && !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text(
                            text = "Buat dan bagikan",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF5F3EA)
                        )
                    }
                }
            }
        }
    }
}

private suspend fun calculateRowCount(
    db: AppDatabase,
    module: ExportModule,
    periodType: PeriodType,
    calendar: Calendar
): Int {
    val (startDate, endDate) = getDateRange(periodType, calendar)
    return when (module) {
        ExportModule.REKAP_KEUANGAN -> {
            val penjualan = if (startDate == null || endDate == null) {
                db.penjualanPanenDao().getAllForExport()
            } else {
                db.penjualanPanenDao().getByDateRange(startDate, endDate)
            }
            val perawatan = if (startDate == null || endDate == null) {
                db.perawatanLahanDao().getAllForExport()
            } else {
                db.perawatanLahanDao().getByDateRange(startDate, endDate)
            }
            val kepentingan = if (startDate == null || endDate == null) {
                db.kepentinganUmumDao().getAllForExport()
            } else {
                db.kepentinganUmumDao().getByDateRange(startDate, endDate)
            }
            penjualan.size + perawatan.size + kepentingan.size
        }
        ExportModule.PENJUALAN_PANEN -> {
            if (startDate == null || endDate == null) {
                db.penjualanPanenDao().getAllForExport().size
            } else {
                db.penjualanPanenDao().getByDateRange(startDate, endDate).size
            }
        }
        ExportModule.PERAWATAN_LAHAN -> {
            if (startDate == null || endDate == null) {
                db.perawatanLahanDao().getAllForExport().size
            } else {
                db.perawatanLahanDao().getByDateRange(startDate, endDate).size
            }
        }
        ExportModule.KEPENTINGAN_UMUM -> {
            if (startDate == null || endDate == null) {
                db.kepentinganUmumDao().getAllForExport().size
            } else {
                db.kepentinganUmumDao().getByDateRange(startDate, endDate).size
            }
        }
        ExportModule.PUPUK_MASUK -> {
            if (startDate == null || endDate == null) {
                db.pupukMasukDao().getAllForExport().size
            } else {
                db.pupukMasukDao().getByDateRange(startDate, endDate).size
            }
        }
        ExportModule.PUPUK_TERPAKAI -> {
            if (startDate == null || endDate == null) {
                db.pupukTerpakaiDao().getAllForExport().size
            } else {
                db.pupukTerpakaiDao().getByDateRange(startDate, endDate).size
            }
        }
    }
}

private fun getDateRange(periodType: PeriodType, calendar: Calendar): Pair<String?, String?> {
    if (periodType == PeriodType.ALL) return Pair(null, null)
    
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH)
    
    return when (periodType) {
        PeriodType.YEAR -> {
            Pair("$year-01-01", "$year-12-31")
        }
        PeriodType.MONTH -> {
            val cal = Calendar.getInstance()
            cal.set(year, month, 1)
            val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            Pair("$year-${(month + 1).toString().padStart(2, '0')}-01", "$year-${(month + 1).toString().padStart(2, '0')}-${lastDay.toString().padStart(2, '0')}")
        }
        PeriodType.ALL -> Pair(null, null)
    }
}

private suspend fun generateAndShareCSV(
    context: Context,
    db: AppDatabase,
    module: ExportModule,
    periodType: PeriodType,
    calendar: Calendar
): File {
    val (startDate, endDate) = getDateRange(periodType, calendar)
    val exportsDir = File(context.cacheDir, "exports")
    if (!exportsDir.exists()) exportsDir.mkdirs()
    
    val periodSuffix = when (periodType) {
        PeriodType.ALL -> "semua"
        PeriodType.YEAR -> "${calendar.get(Calendar.YEAR)}"
        PeriodType.MONTH -> "${calendar.get(Calendar.YEAR)}-${(calendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
    }
    
    val moduleName = when (module) {
        ExportModule.REKAP_KEUANGAN -> "rekap_keuangan"
        ExportModule.PENJUALAN_PANEN -> "penjualan"
        ExportModule.PERAWATAN_LAHAN -> "perawatan"
        ExportModule.KEPENTINGAN_UMUM -> "kepentingan"
        ExportModule.PUPUK_MASUK -> "pupuk_masuk"
        ExportModule.PUPUK_TERPAKAI -> "pupuk_terpakai"
    }
    
    val fileName = "sitani_${moduleName}_${periodSuffix}.csv"
    val file = File(exportsDir, fileName)
    
    file.bufferedWriter().use { writer ->
        writer.write("\uFEFF")
        
        when (module) {
            ExportModule.REKAP_KEUANGAN -> writeRekapKeuanganCSV(writer, db, startDate, endDate)
            ExportModule.PENJUALAN_PANEN -> writePenjualanCSV(writer, db, startDate, endDate)
            ExportModule.PERAWATAN_LAHAN -> writePerawatanCSV(writer, db, startDate, endDate)
            ExportModule.KEPENTINGAN_UMUM -> writeKepentinganCSV(writer, db, startDate, endDate)
            ExportModule.PUPUK_MASUK -> writePupukMasukCSV(writer, db, startDate, endDate)
            ExportModule.PUPUK_TERPAKAI -> writePupukTerpakaiCSV(writer, db, startDate, endDate)
        }
    }
    
    return file
}

internal fun csvEscape(value: String?): String {
    if (value == null) return ""
    // Cegah formula injection saat CSV dibuka di Excel/Sheets
    val safe = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
        "'$value"
    } else {
        value
    }
    val escaped = safe.replace("\"", "\"\"")
    return if (escaped.contains(";") || escaped.contains("\"") || escaped.contains("\n") || escaped.contains("\r")) {
        "\"$escaped\""
    } else {
        escaped
    }
}

private fun formatMoney(value: Long): String {
    return value.toString()
}

private fun formatDecimal(value: Double): String {
    return value.toString().replace(".", ",")
}

private suspend fun writeRekapKeuanganCSV(writer: java.io.BufferedWriter, db: AppDatabase, startDate: String?, endDate: String?) {
    writer.write("Tanggal;Jenis;Kategori;Keterangan;Jumlah;Sumber;Dicatat oleh;Ada foto bukti;Status sinkron\n")
    val profiles = db.profileDao().getAllOnce().associateBy { it.id }
    
    val penjualan = if (startDate == null || endDate == null) {
        db.penjualanPanenDao().getAllForExport()
    } else {
        db.penjualanPanenDao().getByDateRange(startDate, endDate)
    }
    
    val perawatan = if (startDate == null || endDate == null) {
        db.perawatanLahanDao().getAllForExport()
    } else {
        db.perawatanLahanDao().getByDateRange(startDate, endDate)
    }
    
    val kepentingan = if (startDate == null || endDate == null) {
        db.kepentinganUmumDao().getAllForExport()
    } else {
        db.kepentinganUmumDao().getByDateRange(startDate, endDate)
    }
    
    data class RekapRow(val tanggal: String, val jenis: String, val kategori: String, val keterangan: String, val jumlah: Long, val sumber: String, val createdBy: String, val hasFoto: Boolean, val isSynced: Boolean)
    
    val rows = mutableListOf<RekapRow>()
    
    penjualan.forEach {
        rows.add(RekapRow(
            it.tanggalJual,
            "Pemasukan",
            it.jenisTanaman,
            it.keterangan ?: "",
            it.totalHarga,
            "Penjualan Panen",
            it.createdBy,
            it.buktiFotoUrl != null || it.buktiFotoLokal != null,
            it.isSynced
        ))
    }

    perawatan.forEach {
        rows.add(RekapRow(
            it.tanggal,
            "Pengeluaran",
            it.kategoriBiaya,
            it.deskripsi ?: "",
            it.biaya,
            "Perawatan Lahan",
            it.createdBy,
            it.buktiFotoUrl != null || it.buktiFotoLokal != null,
            it.isSynced
        ))
    }

    kepentingan.forEach {
        rows.add(RekapRow(
            it.tanggal,
            "Pengeluaran",
            it.kategoriKegiatan,
            it.deskripsi ?: "",
            it.jumlah,
            "Kepentingan Umum",
            it.createdBy,
            it.buktiFotoUrl != null || it.buktiFotoLokal != null,
            it.isSynced
        ))
    }
    
    rows.sortedBy { it.tanggal }.forEach { row ->
        val creator = profiles[row.createdBy]?.nama?.ifBlank { "-" } ?: "-"
        writer.write("${row.tanggal};${csvEscape(row.jenis)};${csvEscape(row.kategori)};${csvEscape(row.keterangan)};${formatMoney(row.jumlah)};${csvEscape(row.sumber)};${csvEscape(creator)};${if (row.hasFoto) "Ya" else "Tidak"};${if (row.isSynced) "Tersinkron" else "Belum sinkron"}\n")
    }

    val totalPemasukan = rows.filter { it.jenis == "Pemasukan" }.sumOf { it.jumlah }
    val totalPengeluaran = rows.filter { it.jenis == "Pengeluaran" }.sumOf { it.jumlah }
    val saldo = totalPemasukan - totalPengeluaran

    writer.write("\n")
    writer.write("Total Pemasukan;;;;${formatMoney(totalPemasukan)};;;;\n")
    writer.write("Total Pengeluaran;;;;${formatMoney(totalPengeluaran)};;;;\n")
    writer.write("Saldo;;;;${formatMoney(saldo)};;;;\n")
}

private suspend fun writePenjualanCSV(writer: java.io.BufferedWriter, db: AppDatabase, startDate: String?, endDate: String?) {
    writer.write("Tanggal Jual;Jenis Tanaman;Volume (kg);Harga per kg;Total Harga;Nama Pembeli;Keterangan;Dicatat oleh;Ada foto bukti;Status sinkron\n")
    val profiles = db.profileDao().getAllOnce().associateBy { it.id }

    val list = if (startDate == null || endDate == null) {
        db.penjualanPanenDao().getAllForExport()
    } else {
        db.penjualanPanenDao().getByDateRange(startDate, endDate)
    }

    list.forEach { item ->
        val creator = profiles[item.createdBy]?.nama?.ifBlank { "-" } ?: "-"
        writer.write("${item.tanggalJual};${csvEscape(item.jenisTanaman)};${formatDecimal(item.volumeKg)};${formatMoney(item.hargaPerKg)};${formatMoney(item.totalHarga)};${csvEscape(item.namaPembeli)};${csvEscape(item.keterangan)};${csvEscape(creator)};${if (item.buktiFotoUrl != null || item.buktiFotoLokal != null) "Ya" else "Tidak"};${if (item.isSynced) "Tersinkron" else "Belum sinkron"}\n")
    }
}

private suspend fun writePerawatanCSV(writer: java.io.BufferedWriter, db: AppDatabase, startDate: String?, endDate: String?) {
    writer.write("Tanggal;Kategori Biaya;Deskripsi;Biaya;Dicatat oleh;Ada foto bukti;Status sinkron\n")
    val profiles = db.profileDao().getAllOnce().associateBy { it.id }

    val list = if (startDate == null || endDate == null) {
        db.perawatanLahanDao().getAllForExport()
    } else {
        db.perawatanLahanDao().getByDateRange(startDate, endDate)
    }

    list.forEach { item ->
        val creator = profiles[item.createdBy]?.nama?.ifBlank { "-" } ?: "-"
        writer.write("${item.tanggal};${csvEscape(item.kategoriBiaya)};${csvEscape(item.deskripsi)};${formatMoney(item.biaya)};${csvEscape(creator)};${if (item.buktiFotoUrl != null || item.buktiFotoLokal != null) "Ya" else "Tidak"};${if (item.isSynced) "Tersinkron" else "Belum sinkron"}\n")
    }
}

private suspend fun writeKepentinganCSV(writer: java.io.BufferedWriter, db: AppDatabase, startDate: String?, endDate: String?) {
    writer.write("Tanggal;Kategori Kegiatan;Deskripsi;Jumlah;Dicatat oleh;Ada foto bukti;Status sinkron\n")
    val profiles = db.profileDao().getAllOnce().associateBy { it.id }

    val list = if (startDate == null || endDate == null) {
        db.kepentinganUmumDao().getAllForExport()
    } else {
        db.kepentinganUmumDao().getByDateRange(startDate, endDate)
    }

    list.forEach { item ->
        val creator = profiles[item.createdBy]?.nama?.ifBlank { "-" } ?: "-"
        writer.write("${item.tanggal};${csvEscape(item.kategoriKegiatan)};${csvEscape(item.deskripsi)};${formatMoney(item.jumlah)};${csvEscape(creator)};${if (item.buktiFotoUrl != null || item.buktiFotoLokal != null) "Ya" else "Tidak"};${if (item.isSynced) "Tersinkron" else "Belum sinkron"}\n")
    }
}

private suspend fun writePupukMasukCSV(writer: java.io.BufferedWriter, db: AppDatabase, startDate: String?, endDate: String?) {
    writer.write("Tanggal;Nama Pupuk;Kuantitas;Satuan;Harga Satuan;Total Harga;Supplier;Keterangan;Dicatat oleh;Ada foto bukti;Status sinkron\n")
    val profiles = db.profileDao().getAllOnce().associateBy { it.id }

    val list = if (startDate == null || endDate == null) {
        db.pupukMasukDao().getAllForExport()
    } else {
        db.pupukMasukDao().getByDateRange(startDate, endDate)
    }

    list.forEach { item ->
        val creator = profiles[item.createdBy]?.nama?.ifBlank { "-" } ?: "-"
        writer.write("${item.tanggal};${csvEscape(item.namaPupuk)};${formatDecimal(item.kuantitas)};${csvEscape(item.satuan)};${if (item.hargaSatuan != null) formatMoney(item.hargaSatuan) else ""};${if (item.totalHarga != null) formatMoney(item.totalHarga) else ""};${csvEscape(item.supplier)};${csvEscape(item.keterangan)};${csvEscape(creator)};${if (item.buktiFotoUrl != null || item.buktiFotoLokal != null) "Ya" else "Tidak"};${if (item.isSynced) "Tersinkron" else "Belum sinkron"}\n")
    }
}

private suspend fun writePupukTerpakaiCSV(writer: java.io.BufferedWriter, db: AppDatabase, startDate: String?, endDate: String?) {
    writer.write("Tanggal Pakai;Nama Pupuk;Kuantitas;Satuan;Tujuan Pakai;Keterangan;Dicatat oleh;Ada foto bukti;Status sinkron\n")
    val profiles = db.profileDao().getAllOnce().associateBy { it.id }

    val list = if (startDate == null || endDate == null) {
        db.pupukTerpakaiDao().getAllForExport()
    } else {
        db.pupukTerpakaiDao().getByDateRange(startDate, endDate)
    }

    list.forEach { item ->
        val creator = profiles[item.createdBy]?.nama?.ifBlank { "-" } ?: "-"
        writer.write("${item.tanggalPakai};${csvEscape(item.namaPupuk)};${formatDecimal(item.kuantitas)};${csvEscape(item.satuan)};${csvEscape(item.tujuanPakai)};${csvEscape(item.keterangan)};${csvEscape(creator)};${if (item.buktiFotoUrl != null || item.buktiFotoLokal != null) "Ya" else "Tidak"};${if (item.isSynced) "Tersinkron" else "Belum sinkron"}\n")
    }
}

// Membagikan berkas CSV hasil ekspor melalui FileProvider dengan izin baca sementara
private fun shareFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Bagikan CSV")) }
}
