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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.PupukMasukViewModel
import com.example.sitani.ui.components.ConfirmDialog
import com.example.sitani.ui.components.DateField
import com.example.sitani.ui.components.EmptyState
import com.example.sitani.ui.components.FormField
import com.example.sitani.ui.components.MoneyField
import com.example.sitani.ui.components.PeriodFilter
import com.example.sitani.ui.components.PeriodMode
import com.example.sitani.ui.components.matchesPeriod
import com.example.sitani.ui.components.PhotoPickerField
import com.example.sitani.ui.components.RecordCard
import com.example.sitani.ui.layout.LocalSitaniTopBarController
import com.example.sitani.ui.layout.SitaniTopBarConfig
import com.example.sitani.ui.theme.*
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

private val satuanPupukOptions = listOf("Karung", "Kol", "Kg", "Lainnya")
private const val SATUAN_LAINNYA = "Lainnya"

private data class PupukMasukFormSnapshot(
    val tanggal: String,
    val namaPupuk: String,
    val kuantitas: String,
    val satuan: String,
    val satuanLainnya: String,
    val hargaSatuan: String,
    val supplier: String,
    val keterangan: String,
    val buktiFotoLokal: String?
)

private val PupukMasukFormSnapshotSaver = Saver<PupukMasukFormSnapshot, Any>(
    save = { snapshot ->
        arrayOf(
            snapshot.tanggal,
            snapshot.namaPupuk,
            snapshot.kuantitas,
            snapshot.satuan,
            snapshot.satuanLainnya,
            snapshot.hargaSatuan,
            snapshot.supplier,
            snapshot.keterangan,
            snapshot.buktiFotoLokal ?: ""
        )
    },
    restore = { values ->
        val arr = values as Array<String>
        PupukMasukFormSnapshot(
            tanggal = arr[0],
            namaPupuk = arr[1],
            kuantitas = arr[2],
            satuan = arr[3],
            satuanLainnya = arr[4],
            hargaSatuan = arr[5],
            supplier = arr[6],
            keterangan = arr[7],
            buktiFotoLokal = arr[8].takeIf { it.isNotBlank() }
        )
    }
)

private fun sanitizeKuantitas(input: String): String {
    val cleaned = input.filter { it.isDigit() || it == ',' || it == '.' }
    if (cleaned.isBlank()) return ""

    if (cleaned.contains(',')) {
        val parts = cleaned.split(',')
        val intPart = parts[0].filter { it.isDigit() }.toLongOrNull() ?: 0L
        val formattedInt = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(intPart)
        val decPart = parts.getOrNull(1)?.filter { it.isDigit() }?.take(2) ?: ""
        return "$formattedInt,$decPart"
    }

    val rawDigits = cleaned.filter { it.isDigit() }
    if (rawDigits.isBlank()) return ""
    val number = rawDigits.toLongOrNull() ?: 0L
    return NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(number)
}

private fun parseIndonesianNumber(input: String): Double {
    if (input.isBlank()) return 0.0
    val cleaned = input.trim().replace(".", "").replace(",", ".")
    return cleaned.toDoubleOrNull() ?: 0.0
}

private fun formatKuantitas(value: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    return if (value == value.toLong().toDouble()) {
        formatter.format(value.toLong())
    } else {
        String.format(Locale.forLanguageTag("id-ID"), "%.2f", value).trimEnd('0').trimEnd(',')
    }
}

@Composable
fun PupukMasukScreen(
    viewModel: PupukMasukViewModel,
    onNavigateToEdit: (String) -> Unit = {}
) {
    val list by viewModel.allPupukMasuk.collectAsState()
    val creatorNames by viewModel.creatorNames.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedSearchQuery = ""
        } else {
            delay(300L)
            debouncedSearchQuery = searchQuery
        }
    }

    var periodMode by remember { mutableStateOf(PeriodMode.MONTH) }
    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }

    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    val filteredList = remember(list, debouncedSearchQuery, periodMode, selectedCalendar) {
        list.filter { item ->
            val inPeriod = matchesPeriod(item.tanggal, periodMode, selectedCalendar)

            val matchesSearch = debouncedSearchQuery.isBlank() ||
                    item.namaPupuk.contains(debouncedSearchQuery, ignoreCase = true) ||
                    (item.supplier?.contains(debouncedSearchQuery, ignoreCase = true) == true)

            inPeriod && matchesSearch
        }
    }

    val jumlahTransaksi = filteredList.size
    val jumlahJenisPupuk = filteredList.map { it.namaPupuk }.distinct().size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Pupuk Masuk", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    "Jumlah Transaksi",
                    "$jumlahTransaksi",
                    "jumlah catatan",
                    TextSecondary,
                    Modifier.weight(1f)
                )
                StatCard(
                    "Jumlah Jenis Pupuk",
                    "$jumlahJenisPupuk",
                    "varian pupuk",
                    TextSecondary,
                    Modifier.weight(1f)
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama pupuk, supplier...") },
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
                    title = "Belum ada data pupuk masuk",
                    subtitle = "Tambahkan catatan Pupuk Masuk untuk mulai mencatat."
                )
            }
        } else {
            items(filteredList) { item ->
                RecordCard(
                    title = item.namaPupuk,
                    subtitle = "Tgl: ${item.tanggal}",
                    amount = "${formatKuantitas(item.kuantitas)} ${item.satuan}",
                    amountColor = BrandStrong,
                    infoLeft = item.supplier?.let { "Supplier: $it" },
                    infoRight = item.totalHarga?.let { "Rp${formatter.format(it)}" },
                    creatorName = creatorNames[item.createdBy],
                    isSynced = item.isSynced,
                    onClick = { onNavigateToEdit(item.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PupukMasukFormScreen(
    itemId: String?,
    viewModel: PupukMasukViewModel,
    onBack: () -> Unit
) {
    val list by viewModel.allPupukMasuk.collectAsState()
    val existingItem = remember(itemId, list) { list.find { it.id == itemId } }
    val namaPupukSuggestions by viewModel.distinctNamaPupuk.collectAsState()

    val defaultTanggal = remember { java.time.LocalDate.now().toString() }
    val emptySnapshot = remember(defaultTanggal) {
        PupukMasukFormSnapshot(defaultTanggal, "", "", "", "", "", "", "", null)
    }

    var tanggal by rememberSaveable { mutableStateOf(defaultTanggal) }
    var namaPupuk by rememberSaveable { mutableStateOf("") }
    var kuantitasStr by rememberSaveable { mutableStateOf("") }
    var satuan by rememberSaveable { mutableStateOf("") }
    var satuanLainnya by rememberSaveable { mutableStateOf("") }
    var hargaSatuanStr by rememberSaveable { mutableStateOf("") }
    var supplier by rememberSaveable { mutableStateOf("") }
    var keterangan by rememberSaveable { mutableStateOf("") }
    var buktiFotoLokal by rememberSaveable { mutableStateOf<String?>(null) }

    var errTanggal by rememberSaveable { mutableStateOf<String?>(null) }
    var errNamaPupuk by rememberSaveable { mutableStateOf<String?>(null) }
    var errKuantitas by rememberSaveable { mutableStateOf<String?>(null) }
    var errSatuan by rememberSaveable { mutableStateOf<String?>(null) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var initialForm by rememberSaveable(stateSaver = PupukMasukFormSnapshotSaver) { mutableStateOf(emptySnapshot) }
    var formInitialized by rememberSaveable { mutableStateOf(false) }

    var expandedNamaPupuk by remember { mutableStateOf(false) }
    var expandedSatuan by remember { mutableStateOf(false) }

    val currentForm = PupukMasukFormSnapshot(
        tanggal = tanggal,
        namaPupuk = namaPupuk,
        kuantitas = kuantitasStr,
        satuan = satuan,
        satuanLainnya = satuanLainnya,
        hargaSatuan = hargaSatuanStr,
        supplier = supplier,
        keterangan = keterangan,
        buktiFotoLokal = buktiFotoLokal
    )
    val hasChanges = currentForm != initialForm
    val requestExit: () -> Unit = {
        if (hasChanges) showDiscardConfirm = true else onBack()
    }

    BackHandler { requestExit() }

    val topBarController = LocalSitaniTopBarController.current
    val topBarKey = if (itemId == null) "pupuk/masuk/form" else "pupuk/masuk/form/{id}"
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
            val satuanTersimpan = existingItem.satuan
            val satuanTerpilih = if (satuanPupukOptions.contains(satuanTersimpan)) {
                satuanTersimpan
            } else {
                SATUAN_LAINNYA
            }
            val satuanKustom = if (satuanTerpilih == SATUAN_LAINNYA && satuanTersimpan != SATUAN_LAINNYA) {
                satuanTersimpan
            } else {
                ""
            }
            val snapshot = PupukMasukFormSnapshot(
                tanggal = existingItem.tanggal,
                namaPupuk = existingItem.namaPupuk,
                kuantitas = formatKuantitas(existingItem.kuantitas),
                satuan = satuanTerpilih,
                satuanLainnya = satuanKustom,
                hargaSatuan = existingItem.hargaSatuan?.toString() ?: "",
                supplier = existingItem.supplier ?: "",
                keterangan = existingItem.keterangan ?: "",
                buktiFotoLokal = existingItem.buktiFotoLokal
            )
            initialForm = snapshot
            tanggal = snapshot.tanggal
            namaPupuk = snapshot.namaPupuk
            kuantitasStr = snapshot.kuantitas
            satuan = snapshot.satuan
            satuanLainnya = snapshot.satuanLainnya
            hargaSatuanStr = snapshot.hargaSatuan
            supplier = snapshot.supplier
            keterangan = snapshot.keterangan
            buktiFotoLokal = snapshot.buktiFotoLokal
            formInitialized = true
        }
    }

    val kuantitas = parseIndonesianNumber(kuantitasStr)
    val hargaSatuan = hargaSatuanStr.filter { it.isDigit() }.toLongOrNull()
    val satuanEfektif = if (satuan == SATUAN_LAINNYA) satuanLainnya.trim() else satuan
    val totalHarga = if (hargaSatuan != null) (kuantitas * hargaSatuan).toLong() else null
    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    ConfirmDialog(
        showDelete = showDeleteConfirm,
        showDiscard = showDiscardConfirm,
        onDeleteConfirm = {
            showDeleteConfirm = false
            existingItem?.let { viewModel.deletePupukMasuk(it.id) }
            onBack()
        },
        onDeleteDismiss = { showDeleteConfirm = false },
        onDiscardConfirm = {
            showDiscardConfirm = false
            onBack()
        },
        onDiscardDismiss = { showDiscardConfirm = false },
        deleteMessage = "Yakin ingin menghapus data pupuk masuk ini?"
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
                text = if (itemId == null) "Catat Pupuk Masuk" else "Edit Pupuk Masuk",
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
            // 1. Tanggal
            // 1. Tanggal *
            DateField(
                label = "Tanggal",
                dateString = tanggal,
                onDateSelected = { tanggal = it; errTanggal = null },
                isRequired = true,
                errorText = errTanggal
            )

            // 2. Nama pupuk *
            ExposedDropdownMenuBox(
                expanded = expandedNamaPupuk,
                onExpandedChange = { expandedNamaPupuk = !expandedNamaPupuk },
                modifier = Modifier.fillMaxWidth()
            ) {
                FormField(
                    label = "Nama pupuk",
                    value = namaPupuk,
                    onValueChange = { namaPupuk = it; errNamaPupuk = null },
                    placeholder = "cth. Kotoran sapi",
                    isRequired = true,
                    errorText = errNamaPupuk,
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                val filteredSuggestions = namaPupukSuggestions.filter { it.contains(namaPupuk, ignoreCase = true) }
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
                                    errNamaPupuk = null
                                    expandedNamaPupuk = false
                                }
                            )
                        }
                    }
                }
            }

            // 3. Kuantitas * + Satuan * Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    FormField(
                        label = "Kuantitas",
                        value = kuantitasStr,
                        onValueChange = { kuantitasStr = sanitizeKuantitas(it); errKuantitas = null },
                        placeholder = "cth. 25",
                        keyboardType = KeyboardType.Decimal,
                        isRequired = true,
                        errorText = errKuantitas
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    ExposedDropdownMenuBox(
                        expanded = expandedSatuan,
                        onExpandedChange = { expandedSatuan = !expandedSatuan },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FormField(
                            label = "Satuan",
                            value = satuan,
                            onValueChange = {},
                            placeholder = "Pilih satuan",
                            readOnly = true,
                            isRequired = true,
                            errorText = errSatuan,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSatuan) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedSatuan,
                            onDismissRequest = { expandedSatuan = false }
                        ) {
                            satuanPupukOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        satuan = option
                                        errSatuan = null
                                        expandedSatuan = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (satuan == SATUAN_LAINNYA) {
                FormField(
                    label = "Satuan (lainnya)",
                    value = satuanLainnya,
                    onValueChange = { satuanLainnya = it; errSatuan = null },
                    placeholder = "cth. Paket",
                    isRequired = true,
                    errorText = errSatuan
                )
            }

            // 4. Harga satuan (Opsional)
            MoneyField(
                label = "Harga satuan (Opsional)",
                value = hargaSatuanStr,
                onValueChange = { hargaSatuanStr = it },
                placeholder = "cth. 75.000"
            )

            // 5. Total harga Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0F2A1B),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total harga",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFA9BFB0),
                        lineHeight = 19.sp
                    )
                    Text(
                        text = "Rp${formatter.format(totalHarga ?: 0L)}",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF5F3EA),
                        letterSpacing = (-0.01).sp,
                        lineHeight = 32.sp
                    )
                }
            }

            // 6. Supplier (Opsional)
            FormField(
                label = "Supplier (Opsional)",
                value = supplier,
                onValueChange = { supplier = it },
                placeholder = "cth. Koperasi Tani Makmur"
            )

            // 7. Keterangan (Opsional)
            FormField(
                label = "Keterangan (Opsional)",
                value = keterangan,
                onValueChange = { keterangan = it },
                placeholder = "cth. Pembelian bulan ini",
                singleLine = false,
                minLines = 2
            )

            // 8. Foto bukti (Opsional)
            PhotoPickerField(
                photoPath = buktiFotoLokal,
                onPhotoChanged = { buktiFotoLokal = it },
                label = "Foto bukti",
                showLabel = true,
                modifier = Modifier.fillMaxWidth()
            )

            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
        }

        // Bottom Actions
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
                        var bad = false
                        errTanggal = null; errNamaPupuk = null; errKuantitas = null; errSatuan = null

                        if (tanggal.isBlank()) { errTanggal = "Tanggal wajib diisi."; bad = true }
                        val trimmedNama = namaPupuk.trim()
                        if (trimmedNama.isBlank()) { errNamaPupuk = "Nama pupuk wajib diisi."; bad = true }
                        if (kuantitas <= 0) {
                            errKuantitas = "Kuantitas wajib diisi."
                            bad = true
                        } else if (kuantitas > 1_000_000.0) {
                            errKuantitas = "Kuantitas melebihi batas maksimum."
                            bad = true
                        }
                        if (satuanEfektif.isBlank()) { errSatuan = "Satuan wajib diisi."; bad = true }

                        if (hargaSatuan != null && hargaSatuan > 10_000_000_000L) {
                            errorMessage = "Harga satuan melebihi batas maksimum."
                            bad = true
                        }

                        if (!bad) {
                            errorMessage = null
                            viewModel.savePupukMasuk(
                                id = existingItem?.id,
                                tanggal = tanggal,
                                namaPupuk = trimmedNama,
                                kuantitas = kuantitas,
                                satuan = satuanEfektif,
                                hargaSatuan = hargaSatuan,
                                supplier = supplier.ifBlank { null },
                                keterangan = keterangan.ifBlank { null },
                                buktiFotoUrl = existingItem?.buktiFotoUrl,
                                buktiFotoLokal = buktiFotoLokal
                            )
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Simpan", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF5F3EA))
                }
            }
        }
    }
}
