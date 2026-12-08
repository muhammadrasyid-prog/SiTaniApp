package com.example.sitani

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sitani.data.SyncQueueItem
import com.example.sitani.data.SyncQueueViewModel
import com.example.sitani.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncQueueScreen(
    viewModel: SyncQueueViewModel = viewModel(),
    onBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val items by viewModel.queueItems.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    var selectionMode by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf(setOf<String>()) }

    var activeBottomSheetItem by remember { mutableStateOf<SyncQueueItem?>(null) }
    var activeDeleteDialogItems by remember { mutableStateOf<List<SyncQueueItem>?>(null) }

    val failedItems = remember(items) { items.filter { it.isFailed } }
    val waitingItems = remember(items) { items.filter { !it.isFailed } }

    val handleBack = {
        if (selectionMode) {
            selectionMode = false
            selectedItemIds = emptySet()
        } else {
            onBack()
        }
    }

    BackHandler { handleBack() }

    // Bottom Sheet: Action Sheet
    if (activeBottomSheetItem != null) {
        val activeItem = activeBottomSheetItem!!
        ModalBottomSheet(
            onDismissRequest = { activeBottomSheetItem = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Header info
                Column(
                    modifier = Modifier.padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = activeItem.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14231A)
                    )
                    Text(
                        text = activeItem.statusText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeItem.isFailed) Color(0xFFBF3333) else Color(0xFF7A5200)
                    )
                }

                HorizontalDivider(color = Color(0xFFE3E9E5))

                // Option 1: Coba lagi
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            activeBottomSheetItem = null
                            viewModel.syncAll()
                        }
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = "Coba lagi",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF14231A)
                    )
                }

                HorizontalDivider(color = Color(0xFFE3E9E5))

                // Option 2: Lihat / Edit data
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val targetRoute = activeItem.detailRoute
                            activeBottomSheetItem = null
                            onNavigateToDetail(targetRoute)
                        }
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = "Lihat / Edit data",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF14231A)
                    )
                }

                HorizontalDivider(color = Color(0xFFE3E9E5))

                // Option 3: Salin log error
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val errorLog = activeItem.generateErrorLog()
                            activeBottomSheetItem = null
                            clipboardManager.setText(AnnotatedString(errorLog))
                            Toast.makeText(context, "Log error berhasil disalin", Toast.LENGTH_SHORT).show()
                        }
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = "Salin log error",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF14231A)
                    )
                }

                HorizontalDivider(color = Color(0xFFE3E9E5))

                // Option 4: Hapus dari antrean
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val itemToDelete = activeItem
                            activeBottomSheetItem = null
                            activeDeleteDialogItems = listOf(itemToDelete)
                        }
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = "Hapus dari antrean",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFBF3333)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Dialog: Delete Confirmation Dialog
    if (activeDeleteDialogItems != null) {
        val itemsToDelete = activeDeleteDialogItems!!
        Dialog(onDismissRequest = { activeDeleteDialogItems = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Hapus dari antrean?",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14231A)
                    )

                    Text(
                        text = "Data ini belum pernah terkirim ke server. Yang dihapus tidak bisa dikembalikan.",
                        fontSize = 14.sp,
                        color = Color(0xFF5B6659),
                        lineHeight = 19.sp
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFDE8E5),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = if (itemsToDelete.size == 1) {
                                    val item = itemsToDelete.first()
                                    val amountStr = item.subtitle.substringBefore(" · ")
                                    "${item.title} · $amountStr"
                                } else {
                                    "${itemsToDelete.size} data terpilih"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFBF3333)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { activeDeleteDialogItems = null },
                            border = BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = Color(0xFF14231A)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .width(110.dp)
                                .height(52.dp)
                        ) {
                            Text("Batal", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                viewModel.deleteItems(itemsToDelete)
                                activeDeleteDialogItems = null
                                selectedItemIds = emptySet()
                                selectionMode = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF3333)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text("Hapus", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF5F3EA))
                        }
                    }
                }
            }
        }
    }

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
                onClick = handleBack,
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
                text = if (selectionMode) "${selectedItemIds.size} dipilih" else "Antrean Sinkronisasi",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF14231A),
                lineHeight = 28.sp,
                modifier = Modifier.weight(1f)
            )
        }

        // Body Content Scrollable / Empty
        if (items.isEmpty()) {
            // S6 Antrean · Kosong
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE4F3E8),
                    modifier = Modifier.size(96.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF2D7A4F),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Antrean kosong",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14231A)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Semua data sudah terkirim ke server.",
                    fontSize = 14.sp,
                    color = Color(0xFF5B6659),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Group 1: GAGAL
                if (failedItems.isNotEmpty()) {
                    Text(
                        text = "GAGAL · ${failedItems.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF5B6659)
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            failedItems.forEachIndexed { index, item ->
                                if (index > 0) {
                                    HorizontalDivider(color = Color(0xFFE3E9E5))
                                }
                                QueueItemRow(
                                    item = item,
                                    selectionMode = selectionMode,
                                    isSelected = selectedItemIds.contains(item.id),
                                    onToggleSelect = {
                                        selectedItemIds = if (selectedItemIds.contains(item.id)) {
                                            selectedItemIds - item.id
                                        } else {
                                            selectedItemIds + item.id
                                        }
                                    },
                                    onMoreClick = { activeBottomSheetItem = item }
                                )
                            }
                        }
                    }
                }

                // Group 2: MENUNGGU
                if (waitingItems.isNotEmpty()) {
                    Text(
                        text = "MENUNGGU · ${waitingItems.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF5B6659)
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            waitingItems.forEachIndexed { index, item ->
                                if (index > 0) {
                                    HorizontalDivider(color = Color(0xFFE3E9E5))
                                }
                                QueueItemRow(
                                    item = item,
                                    selectionMode = selectionMode,
                                    isSelected = selectedItemIds.contains(item.id),
                                    onToggleSelect = {
                                        selectedItemIds = if (selectedItemIds.contains(item.id)) {
                                            selectedItemIds - item.id
                                        } else {
                                            selectedItemIds + item.id
                                        }
                                    },
                                    onMoreClick = { activeBottomSheetItem = item }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Data yang belum terkirim hanya tersimpan di perangkat ini.",
                    fontSize = 12.sp,
                    color = Color(0xFF5B6659)
                )
            }
        }

        // Bottom Actions Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE3E9E5))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp)
            ) {
                if (items.isEmpty()) {
                    // S6 Antrean Kosong Bottom Action Button
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = "Kembali ke Sinkronisasi",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF5F3EA)
                        )
                    }
                } else if (!selectionMode) {
                    // Action Bar: Normal Mode
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                selectionMode = true
                                selectedItemIds = if (failedItems.isNotEmpty()) failedItems.map { it.id }.toSet() else items.map { it.id }.toSet()
                            },
                            border = BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = Color(0xFFBF3333)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .width(110.dp)
                                .height(52.dp)
                        ) {
                            Text("Pilih", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = { viewModel.syncAll() },
                            enabled = !isSyncing,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Coba kirim semua", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF5F3EA))
                            }
                        }
                    }
                } else {
                    // Action Bar: Batch Selection Mode
                    val selectedCount = selectedItemIds.size
                    val selectedItems = items.filter { selectedItemIds.contains(it.id) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (selectedCount > 0) {
                                    activeDeleteDialogItems = selectedItems
                                }
                            },
                            enabled = selectedCount > 0,
                            border = BorderStroke(1.5.dp, Color(0xFFBF3333)),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = Color(0xFFBF3333)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .width(110.dp)
                                .height(52.dp)
                        ) {
                            Text("Hapus", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                viewModel.syncAll()
                                selectionMode = false
                                selectedItemIds = emptySet()
                            },
                            enabled = !isSyncing && selectedCount > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Coba lagi", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF5F3EA))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueItemRow(
    item: SyncQueueItem,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (selectionMode) {
                    onToggleSelect()
                } else {
                    onMoreClick()
                }
            }
            .padding(start = 16.dp, top = 14.dp, end = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Selection Checkbox
        if (selectionMode) {
            Surface(
                onClick = onToggleSelect,
                shape = RoundedCornerShape(7.dp),
                color = if (isSelected) Color(0xFF2D7A4F) else Color.White,
                border = if (isSelected) null else BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                modifier = Modifier
                    .padding(top = 7.dp)
                    .size(22.dp)
            ) {
                if (isSelected) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F3EA))
                    }
                }
            }
        }

        // Icon Container
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (item.isFailed) Color(0xFFFDE8E5) else Color(0xFFFBEFC8),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (item.isFailed) Icons.Default.Warning else Icons.Default.Refresh,
                    contentDescription = null,
                    tint = if (item.isFailed) Color(0xFFBF3333) else Color(0xFF7A5200),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Title + Subtitle + Error/Status Column
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF14231A),
                lineHeight = 20.sp
            )
            Text(
                text = item.subtitle,
                fontSize = 13.sp,
                color = Color(0xFF5B6659),
                lineHeight = 18.sp
            )
            Text(
                text = item.statusText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (item.isFailed) Color(0xFFBF3333) else Color(0xFF7A5200),
                lineHeight = 16.sp
            )
        }

        // More Vert 3 dots button
        if (!selectionMode) {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Opsi",
                    tint = Color(0xFF5B6659),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
