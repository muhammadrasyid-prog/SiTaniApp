package com.example.sitani

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.PupukTerpakaiViewModel
import com.example.sitani.data.StokPupuk
import com.example.sitani.ui.components.ConfirmDialog
import com.example.sitani.ui.components.DateField
import com.example.sitani.ui.components.EmptyState
import com.example.sitani.ui.components.FormField
import com.example.sitani.ui.components.PhotoPickerField
import com.example.sitani.ui.components.RecordCard
import com.example.sitani.ui.theme.*
import java.util.Calendar

private data class PupukTerpakaiFormSnapshot(
    val tanggal: String,
    val namaPupuk: String,
    val satuan: String,
    val kuantitas: String,
    val tujuanPakai: String,
    val keterangan: String,
    val buktiFotoLokal: String?
)

private val PupukTerpakaiFormSnapshotSaver = Saver<PupukTerpakaiFormSnapshot, Any>(
    save = { snapshot ->
        arrayOf(
            snapshot.tanggal,
            snapshot.namaPupuk,
            snapshot.satuan,
            snapshot.kuantitas,
            snapshot.tujuanPakai,
            snapshot.keterangan,
            snapshot.buktiFotoLokal ?: ""
        )
    },
    restore = { values ->
        val arr = values as Array<String>
        PupukTerpakaiFormSnapshot(
            tanggal = arr[0],
            namaPupuk = arr[1],
            satuan = arr[2],
            kuantitas = arr[3],
            tujuanPakai = arr[4],
            keterangan = arr[5],
            buktiFotoLokal = arr[6].takeIf { it.isNotBlank() }
        )
    }
)

/** Normalisasi nama atau satuan agar pembandingannya konsisten dengan query stok. */
private fun normalisasi(value: String): String = value.trim().lowercase()

private fun samaPupukSatuan(
    namaPupukA: String,
    satuanA: String,
    namaPupukB: String,
    satuanB: String
): Boolean =
    normalisasi(namaPupukA) == normalisasi(namaPupukB) &&
        normalisasi(satuanA) == normalisasi(satuanB)

/** Membolehkan angka desimal dengan satu pemisah (titik atau koma). */
private fun sanitizeKuantitasTerpakai(input: String): String {
    val cleaned = input.filter { it.isDigit() || it == '.' || it == ',' }
    val normalized = cleaned.replace(',', '.')
    val firstDot = normalized.indexOf('.')
    if (firstDot == -1) return normalized
    return normalized.substring(0, firstDot + 1) + normalized.substring(firstDot + 1).replace(".", "")
}

/** Menampilkan kuantitas tanpa desimal yang tidak perlu, mis. 30.0 -> "30". */
private fun formatKuantitasTerpakai(value: Double): String {
    return if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
}

@Composable
fun PupukTerpakaiScreen(
    viewModel: PupukTerpakaiViewModel,
    onNavigateToEdit: (String) -> Unit = {}
) {
    val list by viewModel.allPupukTerpakai.collectAsState()
    val stokList by viewModel.stokPupuk.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    var isYearly by remember { mutableStateOf(false) }
    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }

    val filteredList = remember(list, searchQuery, isYearly, selectedCalendar) {
        val selYear = selectedCalendar.get(Calendar.YEAR)
        val selMonth = selectedCalendar.get(Calendar.MONTH)

        list.filter { item ->
            val parts = item.tanggalPakai.split("-")
            val matchesPeriod = if (parts.size >= 2) {
                val itemYear = parts[0].toIntOrNull() ?: 0
                val itemMonth = parts[1].toIntOrNull()?.minus(1) ?: 0
                if (isYearly) {
                    itemYear == selYear
                } else {
                    itemYear == selYear && itemMonth == selMonth
                }
            } else true

            val matchesSearch = searchQuery.isBlank() ||
                    item.namaPupuk.contains(searchQuery, ignoreCase = true) ||
                    (item.tujuanPakai?.contains(searchQuery, ignoreCase = true) == true)

            matchesPeriod && matchesSearch
        }
    }

    val jumlahPemakaian = filteredList.size

    val periodLabel = remember(isYearly, selectedCalendar) {
        val y = selectedCalendar.get(Calendar.YEAR)
        if (isYearly) {
            "$y"
        } else {
            val months = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
            val m = selectedCalendar.get(Calendar.MONTH)
            "${months.getOrElse(m) { "" }} $y"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Pupuk Terpakai", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        item {
            StokPupukCard(stokList)
        }

        item {
            StatCard(
                "Jumlah Pemakaian",
                "$jumlahPemakaian",
                "catatan pemakaian",
                TextSecondary,
                Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama pupuk, tujuan pakai...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            val cal = selectedCalendar.clone() as Calendar
                            if (isYearly) cal.add(Calendar.YEAR, -1) else cal.add(Calendar.MONTH, -1)
                            selectedCalendar = cal
                        }) {
                            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Sebelumnya")
                        }
                        Text(periodLabel, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        IconButton(onClick = {
                            val cal = selectedCalendar.clone() as Calendar
                            if (isYearly) cal.add(Calendar.YEAR, 1) else cal.add(Calendar.MONTH, 1)
                            selectedCalendar = cal
                        }) {
                            Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Berikutnya")
                        }
                    }
                    Row {
                        TextButton(onClick = { isYearly = false }) {
                            Text("Bulan", color = if (!isYearly) BrandPrimary else TextSecondary, fontWeight = if (!isYearly) FontWeight.Bold else FontWeight.Normal)
                        }
                        TextButton(onClick = { isYearly = true }) {
                            Text("Tahun", color = if (isYearly) BrandPrimary else TextSecondary, fontWeight = if (isYearly) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }

        if (filteredList.isEmpty()) {
            item {
                EmptyState(
                    title = "Belum ada data pupuk terpakai",
                    subtitle = "Tambahkan catatan pemakaian pupuk untuk mulai mencatat."
                )
            }
        } else {
            items(filteredList) { item ->
                RecordCard(
                    title = item.namaPupuk,
                    subtitle = "Tgl: ${item.tanggalPakai}",
                    amount = "${formatKuantitasTerpakai(item.kuantitas)} ${item.satuan}",
                    amountColor = BrandStrong,
                    infoLeft = item.tujuanPakai?.let { "Tujuan: $it" },
                    isSynced = item.isSynced,
                    onClick = { onNavigateToEdit(item.id) }
                )
            }
        }
    }
}

@Composable
private fun StokPupukCard(stokList: List<StokPupuk>) {
    AppCard {
        Text("Stok Pupuk · jumlah tersedia", fontWeight = FontWeight.SemiBold)
        if (stokList.isEmpty()) {
            Text(
                "Belum ada data stok pupuk",
                color = TextSecondary,
                fontSize = 12.sp
            )
        } else {
            stokList.forEach { stok ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${stok.namaPupuk}: ",
                        fontSize = 13.sp,
                        color = TextBody,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${formatKuantitasTerpakai(stok.stok)} ${stok.satuan}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (stok.stok <= 0) WarningStrong else TextBody
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PupukTerpakaiFormScreen(
    itemId: String?,
    viewModel: PupukTerpakaiViewModel,
    onBack: () -> Unit
) {
    val list by viewModel.allPupukTerpakai.collectAsState()
    val existingItem = remember(itemId, list) { list.find { it.id == itemId } }
    val stokList by viewModel.stokPupuk.collectAsState()
    val namaPupukOptions by viewModel.namaPupukOptions.collectAsState()

    val defaultTanggal = remember { java.time.LocalDate.now().toString() }
    val emptySnapshot = remember(defaultTanggal) {
        PupukTerpakaiFormSnapshot(defaultTanggal, "", "", "", "", "", null)
    }

    var tanggal by rememberSaveable { mutableStateOf(defaultTanggal) }
    var namaPupuk by rememberSaveable { mutableStateOf("") }
    var satuan by rememberSaveable { mutableStateOf("") }
    var kuantitasStr by rememberSaveable { mutableStateOf("") }
    var tujuanPakai by rememberSaveable { mutableStateOf("") }
    var keterangan by rememberSaveable { mutableStateOf("") }
    var buktiFotoLokal by rememberSaveable { mutableStateOf<String?>(null) }

    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var initialForm by rememberSaveable(stateSaver = PupukTerpakaiFormSnapshotSaver) { mutableStateOf(emptySnapshot) }
    var formInitialized by rememberSaveable { mutableStateOf(false) }
    val satuanOptions by remember(namaPupuk) { viewModel.satuanOptions(namaPupuk) }
        .collectAsState(initial = emptyList())

    var expandedNamaPupuk by remember { mutableStateOf(false) }
    var expandedSatuan by remember { mutableStateOf(false) }

    val currentForm = PupukTerpakaiFormSnapshot(
        tanggal = tanggal,
        namaPupuk = namaPupuk,
        satuan = satuan,
        kuantitas = kuantitasStr,
        tujuanPakai = tujuanPakai,
        keterangan = keterangan,
        buktiFotoLokal = buktiFotoLokal
    )
    val hasChanges = currentForm != initialForm
    val requestExit: () -> Unit = {
        if (hasChanges) showDiscardConfirm = true else onBack()
    }

    BackHandler { requestExit() }

    LaunchedEffect(existingItem) {
        if (existingItem != null && !formInitialized) {
            val snapshot = PupukTerpakaiFormSnapshot(
                tanggal = existingItem.tanggalPakai,
                namaPupuk = existingItem.namaPupuk,
                satuan = existingItem.satuan,
                kuantitas = formatKuantitasTerpakai(existingItem.kuantitas),
                tujuanPakai = existingItem.tujuanPakai ?: "",
                keterangan = existingItem.keterangan ?: "",
                buktiFotoLokal = existingItem.buktiFotoLokal
            )
            initialForm = snapshot
            tanggal = snapshot.tanggal
            namaPupuk = snapshot.namaPupuk
            satuan = snapshot.satuan
            kuantitasStr = snapshot.kuantitas
            tujuanPakai = snapshot.tujuanPakai
            keterangan = snapshot.keterangan
            buktiFotoLokal = snapshot.buktiFotoLokal
            formInitialized = true
        }
    }

    // Satuan otomatis terpilih bila hanya ada satu pilihan untuk nama terpilih
    LaunchedEffect(namaPupuk, satuanOptions) {
        if (namaPupuk.isNotBlank() && satuan.isBlank() && satuanOptions.size == 1) {
            satuan = satuanOptions.first()
        }
    }

    val kuantitas = kuantitasStr.toDoubleOrNull() ?: 0.0
    val adaPupukMasuk = namaPupukOptions.isNotEmpty()

    // Stok tersedia untuk kombinasi nama dan satuan terpilih.
    // Saat mengedit, kuantitas pemakaian data itu sendiri ditambahkan kembali.
    val stokTersedia = remember(stokList, namaPupuk, satuan, existingItem) {
        val agregat = stokList.firstOrNull {
            samaPupukSatuan(it.namaPupuk, it.satuan, namaPupuk, satuan)
        }?.stok ?: 0.0
        val pemakaianSendiri = if (
            existingItem != null &&
            samaPupukSatuan(existingItem.namaPupuk, existingItem.satuan, namaPupuk, satuan)
        ) {
            existingItem.kuantitas
        } else {
            0.0
        }
        agregat + pemakaianSendiri
    }
    val melebihiStok = adaPupukMasuk && kuantitas > 0 && kuantitas > stokTersedia

    ConfirmDialog(
        showDelete = showDeleteConfirm,
        showDiscard = showDiscardConfirm,
        onDeleteConfirm = {
            showDeleteConfirm = false
            existingItem?.let { viewModel.deletePupukTerpakai(it.id) }
            onBack()
        },
        onDeleteDismiss = { showDeleteConfirm = false },
        onDiscardConfirm = {
            showDiscardConfirm = false
            onBack()
        },
        onDiscardDismiss = { showDiscardConfirm = false },
        deleteMessage = "Yakin ingin menghapus data pupuk terpakai ini?"
    )

    Scaffold(
        topBar = {
            Surface(color = BrandDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconButton(onClick = requestExit) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                        }
                        Text(if (itemId == null) "Tambah Pupuk Terpakai" else "Edit Pupuk Terpakai", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    if (existingItem != null) {
                        TextButton(onClick = { showDeleteConfirm = true }) {
                            Text("Hapus", color = DangerBg)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DateField(
                label = "Tanggal Pakai",
                dateString = tanggal,
                onDateSelected = { tanggal = it }
            )

            // Nama Pupuk dari daftar nama yang sudah pernah dicatat pada Pupuk Masuk
            ExposedDropdownMenuBox(
                expanded = expandedNamaPupuk,
                onExpandedChange = { expandedNamaPupuk = !expandedNamaPupuk },
                modifier = Modifier.fillMaxWidth()
            ) {
                FormField(
                    label = "Nama Pupuk *",
                    value = namaPupuk,
                    onValueChange = {
                        namaPupuk = it
                        satuan = ""
                    },
                    placeholder = "cth. Kotoran sapi",
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                val filteredSuggestions = namaPupukOptions.filter { it.contains(namaPupuk, ignoreCase = true) }
                if (filteredSuggestions.isNotEmpty()) {
                    ExposedDropdownMenu(
                        expanded = expandedNamaPupuk,
                        onDismissRequest = { expandedNamaPupuk = false }
                    ) {
                        filteredSuggestions.forEach { suggestion ->
                            DropdownMenuItem(
                                text = { Text(suggestion) },
                                onClick = {
                                    namaPupuk = suggestion
                                    satuan = ""
                                    expandedNamaPupuk = false
                                }
                            )
                        }
                    }
                }
            }

            // Satuan dari satuan yang dipakai untuk nama pupuk terpilih
            ExposedDropdownMenuBox(
                expanded = expandedSatuan,
                onExpandedChange = { expandedSatuan = !expandedSatuan },
                modifier = Modifier.fillMaxWidth()
            ) {
                FormField(
                    label = "Satuan *",
                    value = satuan,
                    onValueChange = {},
                    placeholder = if (namaPupuk.isBlank()) "Pilih nama pupuk dulu" else "Pilih satuan",
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                if (satuanOptions.isNotEmpty()) {
                    ExposedDropdownMenu(
                        expanded = expandedSatuan,
                        onDismissRequest = { expandedSatuan = false }
                    ) {
                        satuanOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    satuan = option
                                    expandedSatuan = false
                                }
                            )
                        }
                    }
                }
            }

            FormField(
                label = "Kuantitas *",
                value = kuantitasStr,
                onValueChange = { kuantitasStr = sanitizeKuantitasTerpakai(it) },
                placeholder = "cth. 2",
                keyboardType = KeyboardType.Decimal
            )

            if (namaPupuk.isNotBlank() && satuan.isNotBlank()) {
                Text(
                    "Stok tersedia: ${formatKuantitasTerpakai(stokTersedia)} $satuan",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }

            if (melebihiStok) {
                Text(
                    "Kuantitas melebihi stok tersedia. Data tetap bisa disimpan.",
                    fontSize = 12.sp,
                    color = WarningStrong
                )
            }

            if (!adaPupukMasuk) {
                Text(
                    "Belum ada pupuk masuk. Catat pupuk masuk lebih dulu.",
                    fontSize = 13.sp,
                    color = WarningStrong
                )
            }

            FormField(
                label = "Tujuan Pakai (Opsional)",
                value = tujuanPakai,
                onValueChange = { tujuanPakai = it },
                placeholder = "cth. pemupukan lahan blok A"
            )

            FormField(
                label = "Keterangan (Opsional)",
                value = keterangan,
                onValueChange = { keterangan = it },
                placeholder = "cth. pemupukan susulan",
                singleLine = false,
                minLines = 2
            )

            PhotoPickerField(
                photoPath = buktiFotoLokal,
                onPhotoChanged = { buktiFotoLokal = it },
                modifier = Modifier.fillMaxWidth()
            )

            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = requestExit,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceMuted, contentColor = TextPrimary),
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        if (tanggal.isBlank() || namaPupuk.isBlank() || satuan.isBlank() || kuantitas <= 0) {
                            errorMessage = "Mohon lengkapi Tanggal, Nama Pupuk, Satuan, dan Kuantitas dengan benar."
                        } else {
                            errorMessage = null
                            viewModel.savePupukTerpakai(
                                id = existingItem?.id,
                                tanggalPakai = tanggal,
                                namaPupuk = namaPupuk.trim(),
                                kuantitas = kuantitas,
                                satuan = satuan.trim(),
                                tujuanPakai = tujuanPakai.ifBlank { null },
                                keterangan = keterangan.ifBlank { null },
                                buktiFotoUrl = existingItem?.buktiFotoUrl,
                                buktiFotoLokal = buktiFotoLokal
                            )
                            onBack()
                        }
                    },
                    enabled = hasChanges && adaPupukMasuk,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Simpan")
                }
            }
        }
    }
}
