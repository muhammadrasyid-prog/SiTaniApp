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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.PenjualanPanenEntity
import com.example.sitani.data.PenjualanViewModel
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
import com.example.sitani.ui.layout.LocalSitaniTopBarController
import com.example.sitani.ui.layout.SitaniTopBarConfig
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

private fun formatVolume(value: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    return if (value == value.toLong().toDouble()) {
        formatter.format(value.toLong())
    } else {
        String.format(Locale.forLanguageTag("id-ID"), "%.2f", value).trimEnd('0').trimEnd(',')
    }
}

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
fun PenjualanScreen(
    profile: Profile? = null,
    viewModel: PenjualanViewModel,
    onNavigateToAdd: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToExport: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val list by viewModel.allPenjualan.collectAsState()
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
    var customStart by remember { mutableStateOf<String?>(null) }
    var customEnd by remember { mutableStateOf<String?>(null) }

    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    val filteredList = remember(list, debouncedSearchQuery, periodMode, selectedCalendar, customStart, customEnd) {
        list.filter { item ->
            val inPeriod = matchesPeriod(item.tanggalJual, periodMode, selectedCalendar, customStart, customEnd)

            val matchesSearch = debouncedSearchQuery.isBlank() ||
                    item.jenisTanaman.contains(debouncedSearchQuery, ignoreCase = true) ||
                    (item.namaPembeli?.contains(debouncedSearchQuery, ignoreCase = true) == true) ||
                    item.tanggalJual.contains(debouncedSearchQuery, ignoreCase = true)

            inPeriod && matchesSearch
        }
    }

    val totalPenjualan = filteredList.sumOf { it.totalHarga }
    val totalVolume = filteredList.sumOf { it.volumeKg }
    val jumlahTransaksi = filteredList.size

    val groupedByMonth = remember(filteredList) {
        filteredList.groupBy { item ->
            val parts = item.tanggalJual.split("-")
            if (parts.size >= 2) "${parts[0]}-${parts[1]}" else "OTHERS"
        }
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
                    title = "Penjualan",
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
                                selectedCalendar = newCal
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
                            selectedCalendar = Calendar.getInstance()
                            customStart = null
                            customEnd = null
                        }
                    )
                }
            }

            // 3. Total Penjualan Summary Card
            item {
                SitaniSummaryCard(
                    leftLabel = "Total penjualan",
                    leftAmount = "Rp${formatter.format(totalPenjualan)}",
                    leftAmountColor = Color(0xFF1F7A4A),
                    rightLabel = "Volume",
                    rightValue = "${formatter.format(totalVolume)} kg",
                    rightSubtitle = "$jumlahTransaksi transaksi"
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
                                    text = "Cari komoditas atau pembeli",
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
                                                text = item.jenisTanaman,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF14231A)
                                            )
                                            Text(
                                                text = "${formatter.format(item.volumeKg)} kg × Rp${formatter.format(item.hargaPerKg)}",
                                                fontSize = 13.sp,
                                                color = Color(0xFF5B6659)
                                            )
                                            val buyerText = item.namaPembeli?.ifBlank { "-" } ?: "-"
                                            Text(
                                                text = "$buyerText · ${formatDateToDisplayShort(item.tanggalJual)}",
                                                fontSize = 13.sp,
                                                color = Color(0xFF5B6659)
                                            )
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Rp${formatter.format(item.totalHarga)}",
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

    var errTanggal by rememberSaveable { mutableStateOf<String?>(null) }
    var errKomoditas by rememberSaveable { mutableStateOf<String?>(null) }
    var errVolume by rememberSaveable { mutableStateOf<String?>(null) }
    var errHarga by rememberSaveable { mutableStateOf<String?>(null) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var initialForm by rememberSaveable(stateSaver = PenjualanFormSnapshotSaver) { mutableStateOf(emptySnapshot) }
    var formInitialized by rememberSaveable { mutableStateOf(false) }

    // Dynamic suggestion chips from DB
    val dbSuggestions by viewModel.suggestedTanaman.collectAsState()
    val suggestionChips = remember(dbSuggestions) {
        if (dbSuggestions.isNotEmpty()) dbSuggestions else listOf("Padi", "Kedelai", "Jagung")
    }
    val commonKomoditas = remember { listOf("Padi", "Jagung", "Kedelai", "Cabai", "Bawang Merah", "Tomat", "Kacang Tanah") }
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

    val volume = parseIndonesianNumber(volumeKgStr)
    val harga = hargaPerKgStr.filter { it.isDigit() }.toLongOrNull() ?: 0L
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
                text = if (itemId == null) "Catat Penjualan" else "Edit Penjualan",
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
            // 1. Tanggal Jual *
            DateField(
                label = "Tanggal jual",
                dateString = tanggalJual,
                onDateSelected = { tanggalJual = it; errTanggal = null },
                isRequired = true,
                errorText = errTanggal
            )

            // 2. Komoditas * (Input + Dropdown + Suggestion Chips)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expandedKomoditas,
                    onExpandedChange = { expandedKomoditas = !expandedKomoditas },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FormField(
                        label = "Komoditas",
                        value = jenisTanaman,
                        onValueChange = { jenisTanaman = it; errKomoditas = null },
                        placeholder = "cth. Padi",
                        isRequired = true,
                        errorText = errKomoditas,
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
                                        errKomoditas = null
                                        expandedKomoditas = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Suggestion chips (terbaru/tersering)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    suggestionChips.forEach { chipText ->
                        Surface(
                            onClick = { jenisTanaman = chipText; errKomoditas = null },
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

            // 3. Volume * + Harga per kg * Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    FormField(
                        label = "Volume (kg)",
                        value = volumeKgStr,
                        onValueChange = { volumeKgStr = sanitizeVolume(it); errVolume = null },
                        placeholder = "cth. 12.5",
                        keyboardType = KeyboardType.Decimal,
                        isRequired = true,
                        errorText = errVolume
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    MoneyField(
                        label = "Harga per kg",
                        value = hargaPerKgStr,
                        onValueChange = { hargaPerKgStr = it; errHarga = null },
                        placeholder = "cth. 6.500",
                        isRequired = true,
                        errorText = errHarga
                    )
                }
            }

            // 4. Total Harga Card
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
                        text = "Rp${formatter.format(total)}",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF5F3EA),
                        letterSpacing = (-0.01).sp,
                        lineHeight = 32.sp
                    )
                }
            }

            // 5. Pembeli (Opsional)
            FormField(
                label = "Pembeli (Opsional)",
                value = namaPembeli,
                onValueChange = { namaPembeli = it },
                placeholder = "cth. Toko Buah Segar"
            )

            // 6. Keterangan (Opsional)
            FormField(
                label = "Keterangan (Opsional)",
                value = keterangan,
                onValueChange = { keterangan = it },
                placeholder = "cth. Panen musim tanam pertama",
                singleLine = false,
                minLines = 2
            )

            // 7. Foto Bukti (Opsional)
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
                        errTanggal = null; errKomoditas = null; errVolume = null; errHarga = null

                        if (tanggalJual.isBlank()) {
                            errTanggal = "Tanggal jual wajib diisi."
                            bad = true
                        }
                        val trimmedKomoditas = jenisTanaman.trim()
                        if (trimmedKomoditas.isBlank()) {
                            errKomoditas = "Komoditas wajib diisi."
                            bad = true
                        } else if (trimmedKomoditas.matches(Regex("^\\d+$"))) {
                            errKomoditas = "Komoditas tidak boleh hanya berupa angka."
                            bad = true
                        }
                        if (volume <= 0) {
                            errVolume = "Volume wajib diisi."
                            bad = true
                        } else if (volume > 1_000_000.0) {
                            errVolume = "Kuantitas melebihi batas maksimum (1.000.000 kg)."
                            bad = true
                        }

                        if (harga <= 0) {
                            errHarga = "Harga wajib diisi."
                            bad = true
                        } else if (harga > 10_000_000_000L) {
                            errHarga = "Harga per kg melebihi batas maksimum."
                            bad = true
                        }

                        if (!bad) {
                            errorMessage = null
                            viewModel.savePenjualan(
                                id = existingItem?.id,
                                tanggalJual = tanggalJual,
                                jenisTanaman = trimmedKomoditas,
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
