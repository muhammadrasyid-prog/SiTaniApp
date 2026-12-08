package com.example.sitani

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.sitani.ui.motion.AnimatedNumberCounter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sitani.data.DasborViewModel
import com.example.sitani.data.Profile
import com.example.sitani.data.SyncSettings
import com.example.sitani.data.SyncViewModel
import com.example.sitani.ui.components.ProfileMenuDropdown
import com.example.sitani.ui.components.ResponsiveMoneyText
import com.example.sitani.ui.components.SitaniHeaderBar
import com.example.sitani.ui.components.formatCompactMoney
import com.example.sitani.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun getGreetingMessage(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 4..10 -> "Selamat pagi,"
        in 11..14 -> "Selamat siang,"
        in 15..18 -> "Selamat sore,"
        else -> "Selamat malam,"
    }
}

private fun formatDateToDisplayShort(dateStr: String): String {
    return try {
        val parts = dateStr.split("-")
        if (parts.size >= 3) {
            val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
            val day = parts[2].padStart(2, '0')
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
fun DasborScreen(
    profile: Profile? = null,
    onNavigate: (String) -> Unit = {},
    onNavigateToPupuk: (Int) -> Unit = { onNavigate("pupuk") },
    onLogout: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToExport: () -> Unit = {},
    onNavigateToUserManagement: () -> Unit = {},
    syncViewModel: SyncViewModel = viewModel(),
    dasborViewModel: DasborViewModel = viewModel()
) {
    val context = LocalContext.current
    val syncSettings = remember { SyncSettings(context) }
    val unsyncedCount by syncViewModel.unsyncedCount.collectAsState()
    val isSyncing by syncViewModel.isSyncing.collectAsState()

    val lastSyncTime = syncSettings.lastSyncTime
    val dateFormat = remember { SimpleDateFormat("d MMM, HH.mm", Locale.forLanguageTag("id-ID")) }

    val isYearly by dasborViewModel.isYearly.collectAsState()
    val selectedCal by dasborViewModel.selectedCalendar.collectAsState()
    val periodLabel by dasborViewModel.periodLabel.collectAsState()
    val periodStats by dasborViewModel.periodStats.collectAsState()
    val recentTransactions by dasborViewModel.recentTransactions.collectAsState()

    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    val profileName = remember(profile?.nama) {
        profile?.nama?.trim()?.ifBlank { "Pengurus Yayasan" } ?: "Pengurus Yayasan"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 88.dp)
    ) {
        // 1. Header Hero Card (#0F2A1B) - Full Bleed Top, Left, Right
        item {
            Surface(
                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                color = Color(0xFF0F2A1B),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Greeting & User Avatar Row
                    SitaniHeaderBar(
                        title = profileName,
                        subtitle = getGreetingMessage(),
                        profile = profile,
                        modifier = Modifier,
                        titleColor = Color(0xFFF5F3EA),
                        subtitleColor = Color(0xFFA9BFB0),
                        avatarBgColor = Color(0xFFF5F3EA),
                        avatarTextColor = Color(0xFF14231A),
                        onNavigateToProfile = onNavigateToProfile,
                        onNavigateToSettings = onNavigateToSettings,
                        onNavigateToExport = onNavigateToExport,
                        onNavigateToUserManagement = onNavigateToUserManagement,
                        onLogout = onLogout
                    )

                    // Period Switcher & Stepper Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Switcher: Bulan / Tahun
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0x24F5F3EA)
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { dasborViewModel.setPeriodType(false) },
                                    shape = RoundedCornerShape(15.dp),
                                    color = if (!isYearly) Color(0xFFF5F3EA) else Color.Transparent,
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Bulan",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (!isYearly) Color(0xFF14231A) else Color(0xFFA9BFB0),
                                            lineHeight = 19.sp
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { dasborViewModel.setPeriodType(true) },
                                    shape = RoundedCornerShape(15.dp),
                                    color = if (isYearly) Color(0xFFF5F3EA) else Color.Transparent,
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Tahun",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isYearly) Color(0xFF14231A) else Color(0xFFA9BFB0),
                                            lineHeight = 19.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Stepper: ‹ 2026 ›
                        val currentCal = remember { Calendar.getInstance() }
                        val canGoForward = remember(isYearly, selectedCal) {
                            if (isYearly) {
                                selectedCal.get(Calendar.YEAR) < currentCal.get(Calendar.YEAR)
                            } else {
                                val selY = selectedCal.get(Calendar.YEAR)
                                val selM = selectedCal.get(Calendar.MONTH)
                                val curY = currentCal.get(Calendar.YEAR)
                                val curM = currentCal.get(Calendar.MONTH)
                                selY < curY || (selY == curY && selM < curM)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { dasborViewModel.adjustPeriod(false) },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("‹", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F3EA))
                                }
                            }

                            Text(
                                text = periodLabel,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF5F3EA),
                                lineHeight = 22.sp
                            )

                            if (canGoForward) {
                                Surface(
                                    onClick = { dasborViewModel.adjustPeriod(true) },
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("›", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F3EA))
                                    }
                                }
                            } else {
                                Spacer(Modifier.size(28.dp))
                            }
                        }
                    }

                    // Saldo Bersih Display
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SALDO BERSIH · ${periodLabel.uppercase()}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFA9BFB0),
                            letterSpacing = 0.08.sp,
                            lineHeight = 16.sp
                        )

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Rp",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA9BFB0),
                                lineHeight = 40.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            AnimatedNumberCounter(
                                targetValue = periodStats.saldo.toDouble(),
                                formatter = { valVal ->
                                    val longVal = valVal.toLong()
                                    if (kotlin.math.abs(longVal) >= 100_000_000L) {
                                        formatCompactMoney(longVal)
                                    } else {
                                        formatter.format(longVal)
                                    }
                                },
                                style = TextStyle(
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFF5F3EA),
                                    letterSpacing = (-0.5).sp
                                )
                            )
                        }

                        // Status Badge: Surplus / Defisit
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (periodStats.saldo >= 0) Color(0x2E9BE0B3) else Color(0x2EFFB899)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (periodStats.saldo >= 0) "↑" else "↓",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (periodStats.saldo >= 0) Color(0xFF9BE0B3) else Color(0xFFFFB899)
                                )
                                Text(
                                    text = if (periodStats.saldo >= 0) "Surplus" else "Defisit",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (periodStats.saldo >= 0) Color(0xFF9BE0B3) else Color(0xFFFFB899),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0x29F5F3EA))

                    // Pemasukan vs Pengeluaran Row
                    val formattedPemasukan = remember(periodStats.totalPemasukan) {
                        if (periodStats.totalPemasukan >= 1_000_000_000L) {
                            formatCompactMoney(periodStats.totalPemasukan)
                        } else {
                            formatter.format(periodStats.totalPemasukan)
                        }
                    }
                    val formattedPengeluaran = remember(periodStats.totalPengeluaran) {
                        if (periodStats.totalPengeluaran >= 1_000_000_000L) {
                            formatCompactMoney(periodStats.totalPengeluaran)
                        } else {
                            formatter.format(periodStats.totalPengeluaran)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Pemasukan", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFFA9BFB0), lineHeight = 18.sp)
                            Text(
                                "+ Rp$formattedPemasukan",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF9BE0B3),
                                lineHeight = 24.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Pengeluaran", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFFA9BFB0), lineHeight = 18.sp)
                            Text(
                                "− Rp$formattedPengeluaran",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFB899),
                                lineHeight = 24.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Sync Status Card
        item {
            Box(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFE4F1E8),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF2D7A4F),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (unsyncedCount == 0) "Semua data tersimpan" else "$unsyncedCount data belum sinkron",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF14231A)
                                )
                                Text(
                                    text = if (lastSyncTime > 0) "Sinkron terakhir ${dateFormat.format(Date(lastSyncTime))}" else "Belum pernah sinkron",
                                    fontSize = 13.sp,
                                    color = Color(0xFF5B6659)
                                )
                            }
                        }

                        Surface(
                            onClick = { syncViewModel.syncAll() },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, Color(0xFF2D7A4F)),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF2D7A4F)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = Color(0xFF2D7A4F),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Sinkron",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF2D7A4F)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Aktivitas Terbaru Section
        item {
            Column(
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Aktivitas terbaru",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14231A)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (recentTransactions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Belum ada aktivitas terbaru", fontSize = 13.sp, color = TextSecondary)
                        }
                    } else {
                        Column {
                            recentTransactions.forEachIndexed { index, trx ->
                                if (index > 0) {
                                    HorizontalDivider(color = Color(0xFFE3E9E5))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigate(trx.rute) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (trx.isPemasukan) Color(0xFFE4F1E8) else Color(0xFFFBE9E1),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (trx.isPemasukan) Icons.Outlined.ShoppingCart else Icons.Outlined.Build,
                                                    contentDescription = null,
                                                    tint = if (trx.isPemasukan) Color(0xFF2D7A4F) else Color(0xFFB4451F),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = trx.judul,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF14231A)
                                            )
                                            Text(
                                                text = "${trx.modul} · ${formatDateToDisplayShort(trx.tanggal)}",
                                                fontSize = 13.sp,
                                                color = Color(0xFF5B6659)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "${if (trx.isPemasukan) "+" else "−"} Rp${formatter.format(trx.jumlah)}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (trx.isPemasukan) Color(0xFF1F7A4A) else Color(0xFFB4451F)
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

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    androidx.compose.material3.Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { content() }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Card(
        modifier = modifier.defaultMinSize(minHeight = 84.dp),
        shape = RoundedCornerShape(12.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                title,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}
