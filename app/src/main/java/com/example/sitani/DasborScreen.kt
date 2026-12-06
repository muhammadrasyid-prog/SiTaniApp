package com.example.sitani

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.theme.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sitani.data.DasborViewModel
import com.example.sitani.data.SyncSettings
import com.example.sitani.data.SyncViewModel
import com.example.sitani.ui.components.StatusChip
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DasborScreen(
    onNavigate: (String) -> Unit = {},
    onNavigateToPupuk: (Int) -> Unit = { onNavigate("pupuk") },
    onLogout: () -> Unit = {},
    syncViewModel: SyncViewModel = viewModel(),
    dasborViewModel: DasborViewModel = viewModel()
) {
    val context = LocalContext.current
    val syncSettings = remember { SyncSettings(context) }
    val unsyncedCount by syncViewModel.unsyncedCount.collectAsState()
    val isSyncing by syncViewModel.isSyncing.collectAsState()
    val syncMessage by syncViewModel.syncMessage.collectAsState()
    
    val lastSyncTime = syncSettings.lastSyncTime
    val lastSyncResult = syncSettings.lastSyncResult
    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")) }

    val isYearly by dasborViewModel.isYearly.collectAsState()
    val periodLabel by dasborViewModel.periodLabel.collectAsState()
    val periodStats by dasborViewModel.periodStats.collectAsState()
    val stokPupuk by dasborViewModel.stokPupuk.collectAsState()
    val recentTransactions by dasborViewModel.recentTransactions.collectAsState()

    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Dasbor",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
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
                            IconButton(onClick = { dasborViewModel.adjustPeriod(false) }) {
                                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Sebelumnya")
                            }
                            Text(periodLabel, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            IconButton(onClick = { dasborViewModel.adjustPeriod(true) }) {
                                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Berikutnya")
                            }
                        }
                        Row {
                            TextButton(onClick = { dasborViewModel.setPeriodType(false) }) {
                                Text("Bulan", color = if (!isYearly) BrandPrimary else TextSecondary, fontWeight = if (!isYearly) FontWeight.Bold else FontWeight.Normal)
                            }
                            TextButton(onClick = { dasborViewModel.setPeriodType(true) }) {
                                Text("Tahun", color = if (isYearly) BrandPrimary else TextSecondary, fontWeight = if (isYearly) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        "Total Pemasukan",
                        "Rp ${formatter.format(periodStats.totalPemasukan)}",
                        periodLabel,
                        BrandPrimary,
                        Modifier.weight(1f)
                    )
                    StatCard(
                        "Total Pengeluaran",
                        "Rp ${formatter.format(periodStats.totalPengeluaran)}",
                        periodLabel,
                        WarningStrong,
                        Modifier.weight(1f)
                    )
                }
            }
            item {
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Saldo Bersih", fontSize = 12.sp, color = TextSecondary)
                            Text(
                                "Rp ${formatter.format(periodStats.saldo)}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (periodStats.saldo >= 0) BrandPrimary else DangerStrong
                            )
                        }
                        if (periodStats.saldo >= 0) {
                            StatusChip("Surplus", SuccessBg, BrandStrong)
                        } else {
                            StatusChip("Defisit", DangerBg, DangerStrong)
                        }
                    }
                }
            }

            item {
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sinkronisasi", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$unsyncedCount data belum sinkron",
                                fontSize = 12.sp,
                                color = if (unsyncedCount > 0) WarningStrong else TextSecondary
                            )
                            if (lastSyncTime > 0) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Terakhir sinkron: ${dateFormat.format(Date(lastSyncTime))}",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                                if (lastSyncResult.isNotBlank()) {
                                    Text(
                                        text = lastSyncResult,
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                            syncMessage?.let { msg ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = msg,
                                    fontSize = 11.sp,
                                    color = if (msg.contains("berhasil", ignoreCase = true) || msg.contains("Sukses") || msg.contains("Terkirim")) BrandPrimary else DangerStrong
                                )
                            }
                        }

                        TextButton(
                            onClick = { syncViewModel.syncAll() },
                            enabled = !isSyncing
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = BrandPrimary
                                )
                            } else {
                                Text("Sinkronkan sekarang", color = BrandPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item {
                Text("Pintasan", fontWeight = FontWeight.SemiBold)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShortcutCard("Penjualan", { onNavigate("panen") }, Modifier.weight(1f))
                        ShortcutCard(
                            "Perawatan Lahan",
                            { onNavigate("lahan") },
                            Modifier.weight(1f)
                        )
                        ShortcutCard(
                            "Kepentingan Umum",
                            { onNavigate("kepentingan") },
                            Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShortcutCard("Pupuk Masuk", { onNavigateToPupuk(0) }, Modifier.weight(1f))
                        ShortcutCard("Pupuk Terpakai", { onNavigateToPupuk(1) }, Modifier.weight(1f))
                        ShortcutCard("Export Data", { onNavigate("menu/export") }, Modifier.weight(1f))
                    }
                }
            }

            item {
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Stok Pupuk", fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { onNavigate("pupuk") }) {
                            Text("Lihat semua", fontSize = 12.sp, color = BrandPrimary)
                        }
                    }
                    if (stokPupuk.isEmpty()) {
                        Text("Belum ada data pupuk", fontSize = 13.sp, color = TextSecondary)
                    } else {
                        stokPupuk.forEach { item ->
                            StockRow(
                                item.namaPupuk,
                                "${formatter.format(item.stok)} ${item.satuan}",
                                if (item.stok <= 0) WarningStrong else TextSecondary
                            )
                        }
                    }
                }
            }

            item {
                AppCard {
                    Text("Transaksi Terbaru", fontWeight = FontWeight.SemiBold)
                    if (recentTransactions.isEmpty()) {
                        Text("Belum ada transaksi", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            }

            items(recentTransactions) { trx ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(trx.rute) },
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${trx.modul} · ${trx.judul}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(trx.tanggal, fontSize = 11.sp, color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${if (trx.isPemasukan) "+" else "-"} Rp ${formatter.format(trx.jumlah)}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = if (trx.isPemasukan) BrandPrimary else WarningStrong
                            )
                            if (trx.isSynced) StatusChip("Tersinkron", SuccessBg, BrandStrong)
                            else StatusChip("Belum sinkron", WarningBg, WarningText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShortcutCard(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AppCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { content() }
    }
}

@Composable
fun StatCard(title: String, value: String, subtitle: String, valueColor: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, fontSize = 12.sp, color = TextSecondary)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = valueColor)
            Text(subtitle, fontSize = 11.sp, color = TextSecondary)
        }
    }
}

@Composable
fun StockRow(name: String, quantity: String, quantityColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(name, fontSize = 13.sp)
        Text(quantity, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = quantityColor)
    }
}
