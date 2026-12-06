package com.example.sitani

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.PenjualanPanenEntity
import com.example.sitani.data.PenjualanViewModel
import com.example.sitani.ui.components.ConfirmDialog
import com.example.sitani.ui.components.DateField
import com.example.sitani.ui.components.EmptyState
import com.example.sitani.ui.components.FormField
import com.example.sitani.ui.components.MoneyField
import com.example.sitani.ui.components.PeriodFilter
import com.example.sitani.ui.components.PeriodMode
import com.example.sitani.ui.components.matchesPeriod
import com.example.sitani.ui.components.PhotoPickerField
import com.example.sitani.ui.components.StatusChip
import com.example.sitani.ui.theme.*
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

private data class PenjualanFormSnapshot(
    val tanggalJual: String,
    val jenisTanaman: String,
    val volumeKg: String,
    val hargaPerKg: String,
    val namaPembeli: String,
    val keterangan: String,
    val buktiFotoLokal: String?
)

private val PenjualanFormSnapshotSaver = Saver<PenjualanFormSnapshot, Any>(
    save = { snapshot ->
        arrayOf(
            snapshot.tanggalJual,
            snapshot.jenisTanaman,
            snapshot.volumeKg,
            snapshot.hargaPerKg,
            snapshot.namaPembeli,
            snapshot.keterangan,
            snapshot.buktiFotoLokal ?: ""
        )
    },
    restore = { values ->
        val arr = values as Array<String>
        PenjualanFormSnapshot(
            tanggalJual = arr[0],
            jenisTanaman = arr[1],
            volumeKg = arr[2],
            hargaPerKg = arr[3],
            namaPembeli = arr[4],
            keterangan = arr[5],
            buktiFotoLokal = arr[6].takeIf { it.isNotBlank() }
        )
    }
)

private fun sanitizeVolume(input: String): String {
    val cleaned = input.filter { it.isDigit() || it == '.' || it == ',' }
    val normalized = cleaned.replace(',', '.')
    val firstDot = normalized.indexOf('.')
    if (firstDot == -1) return normalized
    return normalized.substring(0, firstDot + 1) + normalized.substring(firstDot + 1).replace(".", "")
}

private fun formatVolume(value: Double): String {
    return if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
}

@Composable
fun PenjualanScreen(
    viewModel: PenjualanViewModel,
    onNavigateToAdd: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {}
) {
    val list by viewModel.allPenjualan.collectAsState()
    val creatorNames by viewModel.creatorNames.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    
    var periodMode by remember { mutableStateOf(PeriodMode.MONTH) }
    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }

    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    val filteredList = remember(list, searchQuery, periodMode, selectedCalendar) {
        list.filter { item ->
            val inPeriod = matchesPeriod(item.tanggalJual, periodMode, selectedCalendar)

            val matchesSearch = searchQuery.isBlank() ||
                    item.jenisTanaman.contains(searchQuery, ignoreCase = true) ||
                    (item.namaPembeli?.contains(searchQuery, ignoreCase = true) == true) ||
                    item.tanggalJual.contains(searchQuery, ignoreCase = true)

            inPeriod && matchesSearch
        }
    }

    val totalPenjualan = filteredList.sumOf { it.totalHarga }
    val totalVolume = filteredList.sumOf { it.volumeKg }
    val jumlahTransaksi = filteredList.size

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAdd,
                containerColor = BrandPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Penjualan")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Penjualan Hasil Panen", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                        "Total Penjualan",
                        "Rp ${formatter.format(totalPenjualan)}",
                        "$jumlahTransaksi transaksi",
                        BrandPrimary,
                        Modifier.weight(1f)
                    )
                    StatCard(
                        "Total Volume",
                        "${formatter.format(totalVolume)} kg",
                        "akumulasi panen",
                        BrandStrong,
                        Modifier.weight(1f)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari komoditas, pembeli, tanggal...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (filteredList.isEmpty()) {
                item {
                    EmptyState()
                }
            } else {
                items(filteredList) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToEdit(item.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.jenisTanaman, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.isSynced) {
                                        StatusChip("Tersinkron", SuccessBg, BrandStrong)
                                    } else {
                                        StatusChip("Belum sinkron", WarningBg, WarningText)
                                    }
                                    Icon(
                                        Icons.Default.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${formatter.format(item.volumeKg)} kg × Rp ${formatter.format(item.hargaPerKg)}", fontSize = 13.sp, color = TextSecondary)
                                Text("Rp ${formatter.format(item.totalHarga)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BrandPrimary)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tgl: ${item.tanggalJual}", fontSize = 12.sp, color = TextSecondary)
                                if (!item.namaPembeli.isNullOrBlank()) {
                                    Text("Pembeli: ${item.namaPembeli}", fontSize = 12.sp, color = TextSecondary)
                                }
                            }
                            com.example.sitani.ui.components.CreatorLabel(name = creatorNames[item.createdBy])
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PenjualanFormScreen(
    itemId: String?,
    viewModel: PenjualanViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val list by viewModel.allPenjualan.collectAsState()
    val existingItem = remember(itemId, list) { list.find { it.id == itemId } }

    val defaultTanggal = remember { java.time.LocalDate.now().toString() }
    val emptySnapshot = remember(defaultTanggal) {
        PenjualanFormSnapshot(defaultTanggal, "", "", "", "", "", null)
    }

    var tanggalJual by rememberSaveable { mutableStateOf(defaultTanggal) }
    var jenisTanaman by rememberSaveable { mutableStateOf("") }
    var volumeKgStr by rememberSaveable { mutableStateOf("") }
    var hargaPerKgStr by rememberSaveable { mutableStateOf("") }
    var namaPembeli by rememberSaveable { mutableStateOf("") }
    var keterangan by rememberSaveable { mutableStateOf("") }
    var buktiFotoLokal by rememberSaveable { mutableStateOf<String?>(null) }

    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var initialForm by rememberSaveable(stateSaver = PenjualanFormSnapshotSaver) { mutableStateOf(emptySnapshot) }
    var formInitialized by rememberSaveable { mutableStateOf(false) }

    // Dropdown suggestions for Komoditas
    val commonKomoditas = listOf("Padi", "Jagung", "Kedelai", "Cabai", "Bawang Merah", "Tomat", "Kacang Tanah")
    var expandedKomoditas by remember { mutableStateOf(false) }

    val currentForm = PenjualanFormSnapshot(
        tanggalJual = tanggalJual,
        jenisTanaman = jenisTanaman,
        volumeKg = volumeKgStr,
        hargaPerKg = hargaPerKgStr,
        namaPembeli = namaPembeli,
        keterangan = keterangan,
        buktiFotoLokal = buktiFotoLokal
    )
    val hasChanges = currentForm != initialForm
    val requestExit: () -> Unit = {
        if (hasChanges) showDiscardConfirm = true else onBack()
    }

    BackHandler { requestExit() }

    val topBarController = LocalSitaniTopBarController.current
    val topBarKey = if (itemId == null) "panen/form" else "panen/form/{id}"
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
            val snapshot = PenjualanFormSnapshot(
                tanggalJual = existingItem.tanggalJual,
                jenisTanaman = existingItem.jenisTanaman,
                volumeKg = formatVolume(existingItem.volumeKg),
                hargaPerKg = existingItem.hargaPerKg.toString(),
                namaPembeli = existingItem.namaPembeli ?: "",
                keterangan = existingItem.keterangan ?: "",
                buktiFotoLokal = existingItem.buktiFotoLokal
            )
            initialForm = snapshot
            tanggalJual = snapshot.tanggalJual
            jenisTanaman = snapshot.jenisTanaman
            volumeKgStr = snapshot.volumeKg
            hargaPerKgStr = snapshot.hargaPerKg
            namaPembeli = snapshot.namaPembeli
            keterangan = snapshot.keterangan
            buktiFotoLokal = snapshot.buktiFotoLokal
            formInitialized = true
        }
    }

    val volume = volumeKgStr.toDoubleOrNull() ?: 0.0
    val harga = hargaPerKgStr.toLongOrNull() ?: 0L
    val total = (volume * harga).roundToLong()
    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    ConfirmDialog(
        showDelete = showDeleteConfirm,
        showDiscard = showDiscardConfirm,
        onDeleteConfirm = {
            showDeleteConfirm = false
            existingItem?.let { viewModel.deletePenjualan(it.id) }
            onBack()
        },
        onDeleteDismiss = { showDeleteConfirm = false },
        onDiscardConfirm = {
            showDiscardConfirm = false
            onBack()
        },
        onDiscardDismiss = { showDiscardConfirm = false }
    )

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tanggal DateField
            DateField(
                label = "Tanggal Jual",
                dateString = tanggalJual,
                onDateSelected = { tanggalJual = it }
            )

            // Komoditas Dropdown / Editable
            ExposedDropdownMenuBox(
                expanded = expandedKomoditas,
                onExpandedChange = { expandedKomoditas = !expandedKomoditas },
                modifier = Modifier.fillMaxWidth()
            ) {
                FormField(
                    label = "Komoditas / Jenis Tanaman *",
                    value = jenisTanaman,
                    onValueChange = { jenisTanaman = it },
                    placeholder = "cth. Padi, Jagung",
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                val filteredSuggestions = commonKomoditas.filter { it.contains(jenisTanaman, ignoreCase = true) }
                if (filteredSuggestions.isNotEmpty()) {
                    ExposedDropdownMenu(
                        expanded = expandedKomoditas,
                        onDismissRequest = { expandedKomoditas = false }
                    ) {
                        filteredSuggestions.forEach { suggestion ->
                            DropdownMenuItem(
                                text = { Text(suggestion) },
                                onClick = {
                                    jenisTanaman = suggestion
                                    expandedKomoditas = false
                                }
                            )
                        }
                    }
                }
            }

            FormField(
                label = "Volume (kg) *",
                value = volumeKgStr,
                onValueChange = { volumeKgStr = sanitizeVolume(it) },
                placeholder = "cth. 12.5",
                keyboardType = KeyboardType.Decimal
            )

            MoneyField(
                label = "Harga per kg (Rp) *",
                value = hargaPerKgStr,
                onValueChange = { hargaPerKgStr = it },
                placeholder = "cth. 5.000"
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = SuccessSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total Harga Otomatis", fontSize = 12.sp, color = TextSecondary)
                    Text("Rp ${formatter.format(total)}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BrandPrimary)
                }
            }

            FormField(
                label = "Pembeli",
                value = namaPembeli,
                onValueChange = { namaPembeli = it },
                placeholder = "cth. Kelompok Tani Makmur"
            )

            FormField(
                label = "Keterangan (Opsional)",
                value = keterangan,
                onValueChange = { keterangan = it },
                placeholder = "cth. Panen musim tanam pertama",
                singleLine = false,
                minLines = 2
            )

            // PhotoPickerField reusable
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
                        if (tanggalJual.isBlank() || jenisTanaman.isBlank() || volume <= 0 || harga <= 0) {
                            errorMessage = "Mohon lengkapi Tanggal, Komoditas, Volume, dan Harga dengan benar."
                        } else {
                            errorMessage = null
                            viewModel.savePenjualan(
                                id = existingItem?.id,
                                tanggalJual = tanggalJual,
                                jenisTanaman = jenisTanaman.trim(),
                                volumeKg = volume,
                                hargaPerKg = harga,
                                namaPembeli = namaPembeli.ifBlank { null },
                                keterangan = keterangan.ifBlank { null },
                                buktiFotoUrl = existingItem?.buktiFotoUrl,
                                buktiFotoLokal = buktiFotoLokal
                            )
                            onBack()
                        }
                    },
                    enabled = hasChanges,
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
