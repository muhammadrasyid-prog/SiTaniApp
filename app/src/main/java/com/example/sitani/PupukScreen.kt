package com.example.sitani

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.sitani.data.Profile
import com.example.sitani.data.PupukMasukEntity
import com.example.sitani.data.PupukMasukViewModel
import com.example.sitani.data.PupukTerpakaiEntity
import com.example.sitani.data.PupukTerpakaiViewModel
import com.example.sitani.ui.components.ActivePeriodChip
import com.example.sitani.ui.motion.SitaniHapticType
import com.example.sitani.ui.motion.sitaniPressable
import com.example.sitani.ui.components.EmptyState
import com.example.sitani.ui.components.PeriodFilterBottomSheet
import com.example.sitani.ui.components.PeriodMode
import com.example.sitani.ui.components.periodLabel
import com.example.sitani.ui.components.SitaniHeaderBar
import com.example.sitani.ui.components.SitaniSummaryCard
import com.example.sitani.ui.components.matchesPeriod
import com.example.sitani.ui.components.sortAndGroupByMonth
import com.example.sitani.ui.theme.SurfaceWhite
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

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

private fun formatKuantitas(value: Double): String {
    return if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
}

internal fun formatRingkasanSatuan(items: List<Pair<Double, String>>): String {
    if (items.isEmpty()) return "0"
    val perSatuan = linkedMapOf<String, Pair<String, Double>>()
    for ((qty, rawSatuan) in items) {
        val label = rawSatuan.trim()
        val key = label.lowercase()
        val prev = perSatuan[key]
        perSatuan[key] = (prev?.first ?: label) to ((prev?.second ?: 0.0) + qty)
    }
    return perSatuan.values.joinToString(" + ") { (label, total) ->
        if (label.isBlank()) formatKuantitas(total) else "${formatKuantitas(total)} $label"
    }
}

@Composable
fun PupukScreen(
    profile: Profile? = null,
    viewModel: PupukMasukViewModel,
    viewModelTerpakai: PupukTerpakaiViewModel,
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    onNavigateToAdd: () -> Unit = {},
    onNavigateToAddTerpakai: () -> Unit = {},
    onNavigateToEdit: (String) -> Unit = {},
    onNavigateToEditTerpakai: (String) -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToExport: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val listMasuk by viewModel.allPupukMasuk.collectAsState()
    val listTerpakai by viewModelTerpakai.allPupukTerpakai.collectAsState()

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

    val filteredListMasuk = remember(listMasuk, debouncedSearchQuery, periodMode, selectedCalendar, customStart, customEnd) {
        listMasuk.filter { item ->
            val inPeriod = matchesPeriod(item.tanggal, periodMode, selectedCalendar, customStart, customEnd)
            val matchesSearch = debouncedSearchQuery.isBlank() ||
                    item.namaPupuk.contains(debouncedSearchQuery, ignoreCase = true) ||
                    (item.supplier?.contains(debouncedSearchQuery, ignoreCase = true) == true)
            inPeriod && matchesSearch
        }
    }

    val filteredListTerpakai = remember(listTerpakai, debouncedSearchQuery, periodMode, selectedCalendar, customStart, customEnd) {
        listTerpakai.filter { item ->
            val inPeriod = matchesPeriod(item.tanggalPakai, periodMode, selectedCalendar, customStart, customEnd)
            val matchesSearch = debouncedSearchQuery.isBlank() ||
                    item.namaPupuk.contains(debouncedSearchQuery, ignoreCase = true) ||
                    (item.tujuanPakai?.contains(debouncedSearchQuery, ignoreCase = true) == true)
            inPeriod && matchesSearch
        }
    }

    val totalPembelian = filteredListMasuk.fold(0L) { acc, item -> acc + (item.totalHarga ?: 0L) }
    val ringkasanSatuanMasuk = remember(filteredListMasuk) {
        formatRingkasanSatuan(filteredListMasuk.map { it.kuantitas to it.satuan })
    }
    val jumlahJenisPupukMasuk = filteredListMasuk.map { it.namaPupuk }.distinct().size

    val ringkasanSatuanTerpakai = remember(filteredListTerpakai) {
        formatRingkasanSatuan(filteredListTerpakai.map { it.kuantitas to it.satuan })
    }
    val jumlahJenisPupukTerpakai = filteredListTerpakai.map { it.namaPupuk }.distinct().size

    val groupedByMonthMasuk = remember(filteredListMasuk) {
        filteredListMasuk.sortAndGroupByMonth({ it.isSynced }, { it.tanggal }, { it.createdAt })
    }

    val groupedByMonthTerpakai = remember(filteredListTerpakai) {
        filteredListTerpakai.sortAndGroupByMonth({ it.isSynced }, { it.tanggalPakai }, { it.createdAt })
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = if (selectedTab == 0) onNavigateToAdd else onNavigateToAddTerpakai,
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
                    title = "Pupuk",
                    profile = profile,
                    onNavigateToProfile = onNavigateToProfile,
                    onNavigateToSettings = onNavigateToSettings,
                    onNavigateToExport = onNavigateToExport,
                    onNavigateToUserManagement = onNavigateToUserManagement,
                    onLogout = onLogout
                )
            }

            // 2. Mode Switcher (Masuk / Terpakai Tab)
            item {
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
                        Surface(
                            onClick = { onTabSelected(0) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selectedTab == 0) Color(0xFF2D7A4F) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .sitaniPressable(pressedScale = 0.97f, hapticType = SitaniHapticType.Light, onClick = { onTabSelected(0) })
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Masuk",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selectedTab == 0) Color(0xFFF5F3EA) else Color(0xFF5B6659)
                                )
                            }
                        }

                        Surface(
                            onClick = { onTabSelected(1) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selectedTab == 1) Color(0xFF2D7A4F) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .sitaniPressable(pressedScale = 0.97f, hapticType = SitaniHapticType.Light, onClick = { onTabSelected(1) })
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Terpakai",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selectedTab == 1) Color(0xFFF5F3EA) else Color(0xFF5B6659)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Period Filter Row (Segmented Buttons + Date Picker)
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

            // 4. Summary Card (Total & Jumlah)
            item {
                SitaniSummaryCard(
                    leftLabel = if (selectedTab == 0) "Total pembelian" else "Total pemakaian",
                    leftAmount = if (selectedTab == 0) "Rp${formatter.format(totalPembelian)}" else ringkasanSatuanTerpakai,
                    rightLabel = "Jumlah",
                    rightValue = if (selectedTab == 0) ringkasanSatuanMasuk else "$jumlahJenisPupukTerpakai",
                    rightSubtitle = if (selectedTab == 0) "$jumlahJenisPupukMasuk jenis pupuk" else "jenis pupuk"
                )
            }

            // 5. Search Bar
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
                                    text = if (selectedTab == 0) "Cari nama pupuk atau supplier" else "Cari nama pupuk atau kegiatan",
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

            // 6. Grouped Transactions List
            if (selectedTab == 0) {
                if (filteredListMasuk.isEmpty()) {
                    item { EmptyState() }
                } else {
                    groupedByMonthMasuk.forEach { (monthKey, itemsInMonth) ->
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
                                                    text = item.namaPupuk,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF14231A)
                                                )
                                                Text(
                                                    text = "${formatKuantitas(item.kuantitas)} ${item.satuan} × Rp${formatter.format(item.hargaSatuan)}",
                                                    fontSize = 13.sp,
                                                    color = Color(0xFF5B6659)
                                                )
                                                val supplierText = item.supplier?.ifBlank { "-" } ?: "-"
                                                Text(
                                                    text = "$supplierText · ${formatDateToDisplayShort(item.tanggal)}",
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
            } else {
                if (filteredListTerpakai.isEmpty()) {
                    item { EmptyState() }
                } else {
                    groupedByMonthTerpakai.forEach { (monthKey, itemsInMonth) ->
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
                                                .clickable { onNavigateToEditTerpakai(item.id) }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = item.namaPupuk,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF14231A)
                                                )
                                                Text(
                                                    text = "${formatKuantitas(item.kuantitas)} ${item.satuan}",
                                                    fontSize = 13.sp,
                                                    color = Color(0xFF5B6659)
                                                )
                                                val tujuanText = item.tujuanPakai?.ifBlank { "-" } ?: "-"
                                                Text(
                                                    text = "$tujuanText · ${formatDateToDisplayShort(item.tanggalPakai)}",
                                                    fontSize = 13.sp,
                                                    color = Color(0xFF5B6659)
                                                )
                                            }

                                            Column(
                                                horizontalAlignment = Alignment.End,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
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
}
