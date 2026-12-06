package com.example.sitani

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.KepentinganUmumViewModel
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
import com.example.sitani.ui.theme.*
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

private data class KepentinganFormSnapshot(
    val tanggal: String,
    val kategoriKegiatan: String,
    val deskripsi: String,
    val jumlah: String,
    val buktiFotoLokal: String?
)

private val KepentinganFormSnapshotSaver = Saver<KepentinganFormSnapshot, Any>(
    save = { snapshot ->
        arrayOf(
            snapshot.tanggal,
            snapshot.kategoriKegiatan,
            snapshot.deskripsi,
            snapshot.jumlah,
            snapshot.buktiFotoLokal ?: ""
        )
    },
    restore = { values ->
        val arr = values as Array<String>
        KepentinganFormSnapshot(
            tanggal = arr[0],
            kategoriKegiatan = arr[1],
            deskripsi = arr[2],
            jumlah = arr[3],
            buktiFotoLokal = arr[4].takeIf { it.isNotBlank() }
        )
    }
)

@Composable
fun KepentinganUmumScreen(
    viewModel: KepentinganUmumViewModel,
    onNavigateToAdd: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {}
) {
    val list by viewModel.allKepentingan.collectAsState()
    val creatorNames by viewModel.creatorNames.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    var periodMode by remember { mutableStateOf(PeriodMode.MONTH) }
    var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }

    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    val filteredList = remember(list, searchQuery, periodMode, selectedCalendar) {
        list.filter { item ->
            val inPeriod = matchesPeriod(item.tanggal, periodMode, selectedCalendar)

            val matchesSearch = searchQuery.isBlank() ||
                    item.kategoriKegiatan.contains(searchQuery, ignoreCase = true) ||
                    (item.deskripsi?.contains(searchQuery, ignoreCase = true) == true)

            inPeriod && matchesSearch
        }
    }

    val totalJumlah = filteredList.sumOf { it.jumlah }
    val jumlahKegiatan = filteredList.size

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAdd,
                containerColor = BrandPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Kepentingan Umum")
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
                Text("Kepentingan Umum", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                        "Total Pengeluaran Umum",
                        "Rp ${formatter.format(totalJumlah)}",
                        "$jumlahKegiatan kegiatan",
                        WarningStrong,
                        Modifier.weight(1f)
                    )
                    StatCard(
                        "Jumlah Kegiatan",
                        "$jumlahKegiatan",
                        "catatan kegiatan",
                        TextSecondary,
                        Modifier.weight(1f)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari kategori, deskripsi...") },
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
                        title = "Belum ada data kepentingan umum",
                        subtitle = "Tambahkan kegiatan kepentingan umum untuk mulai mencatat."
                    )
                }
            } else {
                items(filteredList) { item ->
                    RecordCard(
                        title = item.kategoriKegiatan,
                        subtitle = "Tgl: ${item.tanggal}",
                        amount = "Rp ${formatter.format(item.jumlah)}",
                        amountColor = WarningStrong,
                        infoLeft = item.deskripsi,
                        creatorName = creatorNames[item.createdBy],
                        isSynced = item.isSynced,
                        onClick = { onNavigateToEdit(item.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KepentinganUmumFormScreen(
    itemId: String?,
    viewModel: KepentinganUmumViewModel,
    onBack: () -> Unit
) {
    val list by viewModel.allKepentingan.collectAsState()
    val existingItem = remember(itemId, list) { list.find { it.id == itemId } }

    val defaultTanggal = remember { java.time.LocalDate.now().toString() }
    val emptySnapshot = remember(defaultTanggal) {
        KepentinganFormSnapshot(defaultTanggal, "", "", "", null)
    }

    var tanggal by rememberSaveable { mutableStateOf(defaultTanggal) }
    var kategoriKegiatan by rememberSaveable { mutableStateOf("") }
    var deskripsi by rememberSaveable { mutableStateOf("") }
    var jumlahStr by rememberSaveable { mutableStateOf("") }
    var buktiFotoLokal by rememberSaveable { mutableStateOf<String?>(null) }

    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var initialForm by rememberSaveable(stateSaver = KepentinganFormSnapshotSaver) { mutableStateOf(emptySnapshot) }
    var formInitialized by rememberSaveable { mutableStateOf(false) }

    val currentForm = KepentinganFormSnapshot(
        tanggal = tanggal,
        kategoriKegiatan = kategoriKegiatan,
        deskripsi = deskripsi,
        jumlah = jumlahStr,
        buktiFotoLokal = buktiFotoLokal
    )
    val hasChanges = currentForm != initialForm
    val requestExit: () -> Unit = {
        if (hasChanges) showDiscardConfirm = true else onBack()
    }

    BackHandler { requestExit() }

    val topBarController = LocalSitaniTopBarController.current
    val topBarKey = if (itemId == null) "kepentingan/form" else "kepentingan/form/{id}"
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
            val snapshot = KepentinganFormSnapshot(
                tanggal = existingItem.tanggal,
                kategoriKegiatan = existingItem.kategoriKegiatan,
                deskripsi = existingItem.deskripsi ?: "",
                jumlah = existingItem.jumlah.toString(),
                buktiFotoLokal = existingItem.buktiFotoLokal
            )
            initialForm = snapshot
            tanggal = snapshot.tanggal
            kategoriKegiatan = snapshot.kategoriKegiatan
            deskripsi = snapshot.deskripsi
            jumlahStr = snapshot.jumlah
            buktiFotoLokal = snapshot.buktiFotoLokal
            formInitialized = true
        }
    }

    val jumlah = jumlahStr.toLongOrNull() ?: 0L

    ConfirmDialog(
        showDelete = showDeleteConfirm,
        showDiscard = showDiscardConfirm,
        onDeleteConfirm = {
            showDeleteConfirm = false
            existingItem?.let { viewModel.deleteKepentinganUmum(it.id) }
            onBack()
        },
        onDeleteDismiss = { showDeleteConfirm = false },
        onDiscardConfirm = {
            showDiscardConfirm = false
            onBack()
        },
        onDiscardDismiss = { showDiscardConfirm = false },
        deleteMessage = "Yakin ingin menghapus data kepentingan umum ini?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderDefault),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DateField(
                    label = "Tanggal",
                    dateString = tanggal,
                    onDateSelected = { tanggal = it }
                )

                FormField(
                    label = "Kategori Kegiatan *",
                    value = kategoriKegiatan,
                    onValueChange = { kategoriKegiatan = it },
                    placeholder = "cth. dukungan sekolah, perbaikan jalan"
                )

                FormField(
                    label = "Deskripsi (Opsional)",
                    value = deskripsi,
                    onValueChange = { deskripsi = it },
                    placeholder = "cth. perbaikan jalan desa",
                    singleLine = false,
                    minLines = 2
                )

                MoneyField(
                    label = "Jumlah (Rp) *",
                    value = jumlahStr,
                    onValueChange = { jumlahStr = it },
                    placeholder = "cth. 1.500.000"
                )

                PhotoPickerField(
                    photoPath = buktiFotoLokal,
                    onPhotoChanged = { buktiFotoLokal = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = requestExit,
                border = BorderStroke(1.dp, BorderDefault),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = TextPrimary),
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Batal")
            }
            Button(
                onClick = {
                    if (tanggal.isBlank() || kategoriKegiatan.isBlank() || jumlah <= 0) {
                        errorMessage = "Mohon lengkapi Tanggal, Kategori Kegiatan, dan Jumlah dengan benar."
                    } else {
                        errorMessage = null
                        viewModel.saveKepentinganUmum(
                            id = existingItem?.id,
                            tanggal = tanggal,
                            kategoriKegiatan = kategoriKegiatan.trim(),
                            deskripsi = deskripsi.ifBlank { null },
                            jumlah = jumlah,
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
