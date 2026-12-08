package com.example.sitani

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.data.PupukMasukViewModel
import com.example.sitani.ui.components.ConfirmDialog
import com.example.sitani.ui.components.PhotoPickerField
import com.example.sitani.ui.theme.*
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun formatDateToDisplayLong(dateStr: String): String {
    return try {
        val parsed = LocalDate.parse(dateStr)
        parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))
    } catch (_: Exception) {
        dateStr
    }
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
fun PupukMasukDetailScreen(
    itemId: String,
    viewModel: PupukMasukViewModel,
    onBack: () -> Unit,
    onNavigateToEdit: (String) -> Unit
) {
    val list by viewModel.allPupukMasuk.collectAsState()
    val creatorNames by viewModel.creatorNames.collectAsState()
    val item = remember(itemId, list) { list.find { it.id == itemId } }

    var showDeleteConfirm by remember { mutableStateOf(false) }

    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    var initialLoadFinished by remember { mutableStateOf(false) }

    LaunchedEffect(list) {
        if (list.isNotEmpty()) {
            initialLoadFinished = true
        } else {
            delay(200L)
            initialLoadFinished = true
        }
    }

    if (item == null) {
        if (initialLoadFinished) {
            LaunchedEffect(Unit) { onBack() }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF2D7A4F))
            }
        }
        return
    }

    ConfirmDialog(
        showDelete = showDeleteConfirm,
        showDiscard = false,
        onDeleteConfirm = {
            showDeleteConfirm = false
            viewModel.deletePupukMasuk(item.id)
            onBack()
        },
        onDeleteDismiss = { showDeleteConfirm = false },
        onDiscardConfirm = {},
        onDiscardDismiss = {},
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
                onClick = onBack,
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
                text = "Detail Pupuk Masuk",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF14231A),
                lineHeight = 28.sp,
                modifier = Modifier.weight(1f)
            )
        }

        // Body Content Scrollable
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero Header Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0F2A1B),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.namaPupuk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xBFF5F3EA),
                        lineHeight = 19.sp
                    )

                    Text(
                        text = "Rp${formatter.format(item.totalHarga ?: 0L)}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF5F3EA),
                        lineHeight = 44.sp
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (item.isSynced) Color(0xFFE4F1E8) else Color(0xFFFBEFC8)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isSynced) Icons.Default.Check else Icons.Default.Refresh,
                                contentDescription = null,
                                tint = if (item.isSynced) Color(0xFF2D7A4F) else Color(0xFF7A5200),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (item.isSynced) "Tersinkron" else "Belum sinkron",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (item.isSynced) Color(0xFF2D7A4F) else Color(0xFF7A5200),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // 2. Rincian Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    // Row 1: Tanggal
                    DetailRow("Tanggal", formatDateToDisplayLong(item.tanggal))
                    HorizontalDivider(color = Color(0xFFE3E9E5))

                    // Row 2: Kuantitas
                    DetailRow("Kuantitas", "${formatKuantitas(item.kuantitas)} ${item.satuan}")
                    HorizontalDivider(color = Color(0xFFE3E9E5))

                    // Row 3: Harga satuan
                    val hargaSatuanText = if (item.hargaSatuan != null) "Rp${formatter.format(item.hargaSatuan)} / ${item.satuan}" else "-"
                    DetailRow("Harga satuan", hargaSatuanText)
                    HorizontalDivider(color = Color(0xFFE3E9E5))

                    // Row 4: Supplier
                    DetailRow("Supplier", item.supplier?.ifBlank { "-" } ?: "-")
                    HorizontalDivider(color = Color(0xFFE3E9E5))

                    // Row 5: Dicatat oleh
                    DetailRow("Dicatat oleh", creatorNames[item.createdBy]?.ifBlank { "-" } ?: "-")

                    if (!item.keterangan.isNullOrBlank()) {
                        HorizontalDivider(color = Color(0xFFE3E9E5))
                        DetailRow("Keterangan", item.keterangan)
                    }
                }
            }

            // 3. Foto Bukti
            if (item.buktiFotoLokal != null || item.buktiFotoUrl != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Foto bukti",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF14231A)
                    )
                    PhotoPickerField(
                        photoPath = item.buktiFotoLokal,
                        onPhotoChanged = {},
                        label = "",
                        showLabel = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 4. Note Belum Sinkron
            if (!item.isSynced) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFBEFC8),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = "Data tersimpan di perangkat dan akan terkirim saat sinkron.",
                            fontSize = 12.sp,
                            color = Color(0xFF7A5200),
                            lineHeight = 16.sp
                        )
                    }
                }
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
                    onClick = { showDeleteConfirm = true },
                    border = BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = Color(0xFFBF3333)),
                    modifier = Modifier
                        .width(110.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Hapus", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = { onNavigateToEdit(item.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Edit", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF5F3EA))
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = Color(0xFF5B6659),
            lineHeight = 18.sp
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF14231A),
            lineHeight = 19.sp
        )
    }
}
