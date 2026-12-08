package com.example.sitani

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.KepentinganUmumEntity
import com.example.sitani.data.KepentinganUmumViewModel
import com.example.sitani.data.Profile
import com.example.sitani.ui.components.ConfirmDialog
import com.example.sitani.ui.components.DateField
import com.example.sitani.ui.components.EmptyState
import com.example.sitani.ui.components.FormField
import com.example.sitani.ui.components.MoneyField
import com.example.sitani.ui.components.ActivePeriodChip
import com.example.sitani.ui.components.PeriodFilterBottomSheet
import com.example.sitani.ui.components.PeriodMode
import com.example.sitani.ui.components.periodLabel
import com.example.sitani.ui.components.PhotoPickerField
import com.example.sitani.ui.components.SitaniHeaderBar
import com.example.sitani.ui.components.SitaniSummaryCard
import com.example.sitani.ui.components.matchesPeriod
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

private fun formatMonthGroupHeader(dateStr: String): String {
    return try {
        val parts = dateStr.split("-")
        if (parts.size >= 2) {
            val year = parts[0]
            val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
            val months = listOf(
                "JANUARI", "FEBRUARI", "MARET", "APRIL", "MEI", "JUNI",
                "JULI", "AGUSTUS", "SEPTEMBER", "OKTOBER", "NOVEMBER", "DESEMBER"
            )
            "${months.getOrElse(monthIdx) { "" }} $year"
        } else {
            dateStr.uppercase()
        }
    } catch (_: Exception) {
        dateStr.uppercase()
    }
}

private fun formatDateToDisplayShort(dateStr: String): String {
    return try {
        val parts = dateStr.split("-")
        if (parts.size >= 3) {
            val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
            val day = parts[2].toIntOrNull() ?: parts[2]
            val shortMonths = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
            val monthStr = shortMonths.getOrElse(monthIdx) { parts[1] }
            "$day $monthStr"
        } else {
            dateStr
        }
    } catch (_: Exception) {
        dateStr
    }
}

@Composable
fun KepentinganUmumScreen(
    profile: Profile? = null,
    viewModel: KepentinganUmumViewModel,
    onNavigateToAdd: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToExport: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val list by viewModel.allKepentingan.collectAsState()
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

    val now = remember { Calendar.getInstance() }
    var periodMode by rememberSaveable { mutableStateOf(PeriodMode.MONTH) }
    var selectedYear by rememberSaveable { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var selectedMonth by rememberSaveable { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var customStart by rememberSaveable { mutableStateOf<String?>(null) }
    var customEnd by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedCalendar = remember(selectedYear, selectedMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth)
        }
    }

    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    val filteredList = remember(list, debouncedSearchQuery, periodMode, selectedCalendar, customStart, customEnd) {
        list.filter { item ->
            val inPeriod = matchesPeriod(item.tanggal, periodMode, selectedCalendar, customStart, customEnd)

            val matchesSearch = debouncedSearchQuery.isBlank() ||
                    item.kategoriKegiatan.contains(debouncedSearchQuery, ignoreCase = true) ||
                    (item.deskripsi?.contains(debouncedSearchQuery, ignoreCase = true) == true)

            inPeriod && matchesSearch
        }.sortedWith(
            compareBy<KepentinganUmumEntity> { it.isSynced }
                .thenByDescending { it.tanggal }
                .thenByDescending { it.createdAt }
        )
    }

    val totalJumlah = filteredList.sumOf { it.jumlah }
    val jumlahKegiatan = filteredList.size

    val groupedByMonth = remember(filteredList) {
        filteredList.groupBy { item ->
            val parts = item.tanggal.split("-")
            if (parts.size >= 2) "${parts[0]}-${parts[1]}" else "OTHERS"
        }.toList()
            .sortedByDescending { (key, _) -> if (key == "OTHERS") "" else key }
            .toMap()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAdd,
                containerColor = Color(0xFF2D7A4F),
                contentColor = Color(0xFFF5F3EA),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.height(56.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Catat",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header Title & Avatar
            item {
                SitaniHeaderBar(
                    title = "Kepentingan Umum",
                    profile = profile,
                    onNavigateToProfile = onNavigateToProfile,
                    onNavigateToSettings = onNavigateToSettings,
                    onNavigateToExport = onNavigateToExport,
                    onNavigateToUserManagement = onNavigateToUserManagement,
                    onLogout = onLogout
                )
            }

            // 2. Period Filter Row (Segmented Buttons + Date Picker)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(
                                PeriodMode.MONTH to "Bulan ini",
                                PeriodMode.YEAR to "Tahun ini",
                                PeriodMode.ALL to "Semua"
                            ).forEach { (pMode, label) ->
                                val isSelected = periodMode == pMode
                                Surface(
                                    onClick = { periodMode = pMode },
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

                    val currentCal = remember { Calendar.getInstance() }
                    val isFilterActive = periodMode == PeriodMode.CUSTOM || (
                        periodMode == PeriodMode.MONTH && (
                            selectedCalendar.get(Calendar.MONTH) != currentCal.get(Calendar.MONTH) ||
                            selectedCalendar.get(Calendar.YEAR) != currentCal.get(Calendar.YEAR)
                        )
                    )

                    var showPeriodSheet by remember { mutableStateOf(false) }
                    Surface(
                        onClick = { showPeriodSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isFilterActive) Color(0xFF2D7A4F) else Color.White,
                        border = if (isFilterActive) null else BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Pilih Tanggal",
                                tint = if (isFilterActive) Color(0xFFF5F3EA) else Color(0xFF14231A),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (showPeriodSheet) {
                        PeriodFilterBottomSheet(
                            onDismissRequest = { showPeriodSheet = false },
                            selectedCalendar = selectedCalendar,
                            onPeriodApplied = { newMode, newCal, start, end ->
                                periodMode = newMode
                                selectedYear = newCal.get(Calendar.YEAR)
                                selectedMonth = newCal.get(Calendar.MONTH)
                                customStart = start
                                customEnd = end
                            }
                        )
                    }
                }
            }

            if (periodMode == PeriodMode.CUSTOM || (periodMode == PeriodMode.MONTH && (selectedCalendar.get(Calendar.MONTH) != Calendar.getInstance().get(Calendar.MONTH) || selectedCalendar.get(Calendar.YEAR) != Calendar.getInstance().get(Calendar.YEAR)))) {
                item {
                    ActivePeriodChip(
                        label = periodLabel(periodMode, selectedCalendar, customStart, customEnd),
                        onReset = {
                            periodMode = PeriodMode.MONTH
                            val nowCal = Calendar.getInstance()
                            selectedYear = nowCal.get(Calendar.YEAR)
                            selectedMonth = nowCal.get(Calendar.MONTH)
                            customStart = null
                            customEnd = null
                        }
                    )
                }
            }

            // 3. Total Pengeluaran Summary Card
            item {
                SitaniSummaryCard(
                    leftLabel = "Total pengeluaran",
                    leftAmount = "Rp${formatter.format(totalJumlah)}",
                    rightLabel = "Kegiatan",
                    rightValue = "$jumlahKegiatan",
                    rightSubtitle = "catatan"
                )
            }

            // 4. Search Bar
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color(0xFF5B6659),
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Cari kategori atau deskripsi",
                                    fontSize = 15.sp,
                                    color = Color(0xFF5B6659)
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 15.sp,
                                    color = Color(0xFF14231A)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 5. Grouped Transactions List
            if (filteredList.isEmpty()) {
                item {
                    EmptyState()
                }
            } else {
                groupedByMonth.forEach { (monthKey, itemsInMonth) ->
                    item {
                        Text(
                            text = formatMonthGroupHeader(monthKey),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF5B6659),
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                itemsInMonth.forEachIndexed { index, item ->
                                    if (index > 0) {
                                        HorizontalDivider(color = Color(0xFFE3E9E5))
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onNavigateToEdit(item.id) }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = item.kategoriKegiatan,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF14231A)
                                            )
                                            if (!item.deskripsi.isNullOrBlank()) {
                                                Text(
                                                    text = item.deskripsi,
                                                    fontSize = 13.sp,
                                                    color = Color(0xFF5B6659)
                                                )
                                            }
                                            Text(
                                                text = formatDateToDisplayShort(item.tanggal),
                                                fontSize = 13.sp,
                                                color = Color(0xFF5B6659)
                                            )
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Rp${formatter.format(item.jumlah)}",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF14231A)
                                            )

                                            if (item.isSynced) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Tersinkron",
                                                    tint = Color(0xFF2D7A4F),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color(0xFFFBEFC8)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "Belum sinkron",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Color(0xFF7A5200)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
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

    var errTanggal by rememberSaveable { mutableStateOf<String?>(null) }
    var errKategori by rememberSaveable { mutableStateOf<String?>(null) }
    var errJumlah by rememberSaveable { mutableStateOf<String?>(null) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var initialForm by rememberSaveable(stateSaver = KepentinganFormSnapshotSaver) { mutableStateOf(emptySnapshot) }
    var formInitialized by rememberSaveable { mutableStateOf(false) }

    val dbSuggestions by viewModel.suggestedKategori.collectAsState()
    val suggestionChips = remember(dbSuggestions) {
        if (dbSuggestions.isNotEmpty()) dbSuggestions else listOf("Jalan", "Jembatan", "Saluran air")
    }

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

    val jumlah = jumlahStr.filter { it.isDigit() }.toLongOrNull() ?: 0L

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
                text = if (itemId == null) "Catat Kepentingan Umum" else "Edit Kepentingan Umum",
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
            // 1. Tanggal *
            DateField(
                label = "Tanggal",
                dateString = tanggal,
                onDateSelected = { tanggal = it; errTanggal = null },
                isRequired = true,
                errorText = errTanggal
            )

            // 2. Kategori kegiatan * (Input + Suggestion Chips)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormField(
                    label = "Kategori kegiatan",
                    value = kategoriKegiatan,
                    onValueChange = { kategoriKegiatan = it; errKategori = null },
                    placeholder = "cth. Perbaikan Jalan Tani",
                    isRequired = true,
                    errorText = errKategori
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    suggestionChips.forEach { chipText ->
                        Surface(
                            onClick = { kategoriKegiatan = chipText; errKategori = null },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = chipText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF14231A),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }

            // 3. Jumlah dana *
            MoneyField(
                label = "Jumlah dana",
                value = jumlahStr,
                onValueChange = { jumlahStr = it; errJumlah = null },
                placeholder = "cth. 1.250.000",
                isRequired = true,
                errorText = errJumlah
            )

            // 4. Deskripsi (Opsional)
            FormField(
                label = "Deskripsi (Opsional)",
                value = deskripsi,
                onValueChange = { deskripsi = it },
                placeholder = "cth. Pengecoran akses jalan utama antar blok kebun",
                singleLine = false,
                minLines = 2
            )

            // 5. Foto bukti (Opsional)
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

        // Bottom Actions Bar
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
                        errTanggal = null; errKategori = null; errJumlah = null
                        if (tanggal.isBlank()) { errTanggal = "Tanggal wajib diisi."; bad = true }
                        val trimmedKategori = kategoriKegiatan.trim()
                        if (trimmedKategori.isBlank()) { errKategori = "Kategori kegiatan wajib diisi."; bad = true }
                        if (jumlah <= 0) {
                            errJumlah = "Jumlah dana wajib diisi."
                            bad = true
                        } else if (jumlah > 10_000_000_000L) {
                            errJumlah = "Jumlah dana melebihi batas maksimum."
                            bad = true
                        }

                        if (!bad) {
                            errorMessage = null
                            viewModel.saveKepentinganUmum(
                                id = existingItem?.id,
                                tanggal = tanggal,
                                kategoriKegiatan = trimmedKategori,
                                deskripsi = deskripsi.ifBlank { null },
                                jumlah = jumlah,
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
