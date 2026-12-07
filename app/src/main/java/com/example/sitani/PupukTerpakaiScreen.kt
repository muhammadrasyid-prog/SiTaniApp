package com.example.sitani

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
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
import com.example.sitani.ui.components.PeriodFilter
import com.example.sitani.ui.components.PeriodMode
import com.example.sitani.ui.components.matchesPeriod
import com.example.sitani.ui.components.PhotoPickerField
import com.example.sitani.ui.components.RecordCard
import com.example.sitani.ui.layout.LocalSitaniTopBarController
import com.example.sitani.ui.layout.SitaniTopBarConfig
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
    val creatorNames by viewModel.creatorNames.collectAsState()
    val stokList by viewModel.stokPupuk.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    var periodMode by remember { mutableStateOf(PeriodMode.MONTH) }
    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }

    val filteredList = remember(list, searchQuery, periodMode, selectedCalendar) {
        list.filter { item ->
            val inPeriod = matchesPeriod(item.tanggalPakai, periodMode, selectedCalendar)

            val matchesSearch = searchQuery.isBlank() ||
                    item.namaPupuk.contains(searchQuery, ignoreCase = true) ||
                    (item.tujuanPakai?.contains(searchQuery, ignoreCase = true) == true)

            inPeriod && matchesSearch
        }
    }

    val jumlahPemakaian = filteredList.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Pupuk Terpakai", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        item {
            PeriodFilter(
                mode = periodMode,
                selectedCalendar = selectedCalendar,
                onModeChange = { periodMode = it },
                onCalendarChange = { selectedCalendar = it }
            )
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
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandPrimary,
                    unfocusedBorderColor = BorderDefault,
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = SurfaceWhite
                )
            )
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
                    creatorName = creatorNames[item.createdBy],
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

    val topBarController = LocalSitaniTopBarController.current
    val topBarKey = if (itemId == null) "pupuk/terpakai/form" else "pupuk/terpakai/form/{id}"
    LaunchedEffect(hasChanges, existingItem, topBarKey) {
        topBarController.update(
            SitaniTopBarConfig(
                key = topBarKey,
                onBack = requestExit,
                actions = {
                    if (existingItem != null) {
                        TextButton(onClick = { showDeleteConfirm = true }) {
                            Text("Hapus", color = DangerBg)
                        }
                    }
                }
            )
        )
    }
    DisposableEffect(topBarKey) {
        SessionGuard.formEntered()
        onDispose {
            topBarController.clear(topBarKey)
            SessionGuard.formExited()
        }
    }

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
                onClick = requestExit,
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
                text = if (itemId == null) "Catat Pupuk Terpakai" else "Edit Pupuk Terpakai",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF14231A),
                lineHeight = 28.sp,
                modifier = Modifier.weight(1f)
            )

            if (existingItem != null) {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Hapus",
                        tint = DangerStrong
                    )
                }
            }
        }

        // Form Body Scrollable
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Tanggal Pakai
            DateField(
                label = "Tanggal pakai",
                dateString = tanggal,
                onDateSelected = { tanggal = it }
            )

            // 2. Nama Pupuk & Stok Chip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expandedNamaPupuk,
                    onExpandedChange = { expandedNamaPupuk = !expandedNamaPupuk },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FormField(
                        label = "Nama pupuk",
                        value = namaPupuk,
                        onValueChange = {},
                        placeholder = "Pilih nama pupuk",
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedNamaPupuk) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    if (namaPupukOptions.isNotEmpty()) {
                        ExposedDropdownMenu(
                            expanded = expandedNamaPupuk,
                            onDismissRequest = { expandedNamaPupuk = false }
                        ) {
                            namaPupukOptions.forEach { suggestion ->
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

                if (namaPupuk.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE4F1E8)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Stok tersedia ${formatKuantitasTerpakai(stokTersedia)} ${satuan.ifBlank { "kg" }}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2D7A4F),
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // 3. Jumlah Dipakai
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FormField(
                    label = "Jumlah dipakai",
                    value = kuantitasStr,
                    onValueChange = { kuantitasStr = sanitizeKuantitasTerpakai(it) },
                    placeholder = "cth. 25",
                    keyboardType = KeyboardType.Decimal
                )

                if (melebihiStok) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = Color(0xFFB3261E),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Melebihi stok. Maksimal ${formatKuantitasTerpakai(stokTersedia)} ${satuan.ifBlank { "kg" }}.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFB3261E),
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // 4. Tujuan Pakai (Opsional)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tujuan pakai", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF14231A))
                    Text("Opsional", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF5B6659))
                }
                FormField(
                    label = "",
                    value = tujuanPakai,
                    onValueChange = { tujuanPakai = it },
                    placeholder = "cth. Pemupukan lahan pepaya blok A"
                )
            }

            // 5. Keterangan (Opsional)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Keterangan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF14231A))
                    Text("Opsional", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF5B6659))
                }
                FormField(
                    label = "",
                    value = keterangan,
                    onValueChange = { keterangan = it },
                    placeholder = "cth. Pemupukan dasar"
                )
            }

            // 6. Foto Bukti (Opsional)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Foto bukti", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF14231A))
                    Text("Opsional", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF5B6659))
                }
                PhotoPickerField(
                    photoPath = buktiFotoLokal,
                    onPhotoChanged = { buktiFotoLokal = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
        }

        // Bottom Actions Bar
        val canSave = hasChanges && (adaPupukMasuk || existingItem != null) && !melebihiStok
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE3E9E5))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = requestExit,
                    border = BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = Color(0xFF14231A)),
                    modifier = Modifier
                        .width(110.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Batal", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (tanggal.isBlank() || namaPupuk.isBlank() || kuantitas <= 0) {
                            errorMessage = "Mohon lengkapi Tanggal, Nama Pupuk, dan Kuantitas dengan benar."
                        } else if (melebihiStok) {
                            errorMessage = "Kuantitas melebihi stok tersedia."
                        } else {
                            errorMessage = null
                            viewModel.savePupukTerpakai(
                                id = existingItem?.id,
                                tanggalPakai = tanggal,
                                namaPupuk = namaPupuk.trim(),
                                kuantitas = kuantitas,
                                satuan = satuan.ifBlank { "kg" }.trim(),
                                tujuanPakai = tujuanPakai.ifBlank { null },
                                keterangan = keterangan.ifBlank { null },
                                buktiFotoUrl = existingItem?.buktiFotoUrl,
                                buktiFotoLokal = buktiFotoLokal
                            )
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canSave) Color(0xFF2D7A4F) else Color(0xFFD5DCD3)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Simpan",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canSave) Color(0xFFF5F3EA) else Color(0xFF5B6659)
                    )
                }
            }
        }
    }
}
