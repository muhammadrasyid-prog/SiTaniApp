package com.example.sitani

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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sitani.data.SyncScheduler
import com.example.sitani.data.SyncSettings
import com.example.sitani.data.SyncTimeSlot
import com.example.sitani.data.SyncViewModel
import com.example.sitani.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncSettingsScreen(
    syncViewModel: SyncViewModel = viewModel(),
    onBack: () -> Unit = {},
    onNavigateToQueue: () -> Unit = {}
) {
    val context = LocalContext.current
    val syncSettings = remember { SyncSettings(context) }
    
    var scheduleEnabled by remember { mutableStateOf(syncSettings.isScheduleEnabled) }
    var timeSlots by remember { mutableStateOf(syncSettings.timeSlots) }
    var lastSyncTime by remember { mutableStateOf(syncSettings.lastSyncTime) }
    var lastSyncResult by remember { mutableStateOf(syncSettings.lastSyncResult) }
    var failedCount by remember { mutableStateOf(syncSettings.failedCount) }
    var lastReceivedCount by remember { mutableStateOf(syncSettings.lastReceivedCount) }
    var lastPhotoCount by remember { mutableStateOf(syncSettings.lastPhotoCount) }

    var editingSlotIndex by remember { mutableStateOf<Int?>(null) }
    
    val isSyncing by syncViewModel.isSyncing.collectAsState()
    val syncMessage by syncViewModel.syncMessage.collectAsState()
    val unsyncedCount by syncViewModel.unsyncedCount.collectAsState()

    val dateFormat = remember { SimpleDateFormat("d MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID")) }

    LaunchedEffect(isSyncing, syncMessage) {
        lastSyncTime = syncSettings.lastSyncTime
        lastSyncResult = syncSettings.lastSyncResult
        failedCount = syncSettings.failedCount
        lastReceivedCount = syncSettings.lastReceivedCount
        lastPhotoCount = syncSettings.lastPhotoCount
        timeSlots = syncSettings.timeSlots
    }

    if (editingSlotIndex != null) {
        val index = editingSlotIndex!!
        val currentSlot = timeSlots.getOrNull(index) ?: SyncTimeSlot(12, 0)
        key(index) {
            val timePickerState = rememberTimePickerState(
                initialHour = currentSlot.hour,
                initialMinute = currentSlot.minute,
                is24Hour = true
            )
            AlertDialog(
                onDismissRequest = { editingSlotIndex = null },
                shape = RoundedCornerShape(28.dp),
                containerColor = Color.White,
                title = {
                    Text(
                        text = "Pilih Jam Sinkronisasi",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14231A)
                    )
                },
                text = {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(
                            LocalDensity provides Density(
                                density = LocalDensity.current.density,
                                fontScale = (LocalDensity.current.fontScale * 0.80f).coerceAtMost(0.85f)
                            )
                        ) {
                            TimePicker(
                                state = timePickerState,
                                colors = TimePickerDefaults.colors(
                                    clockDialColor = Color(0xFFF1F6F3),
                                    clockDialSelectedContentColor = Color(0xFFF5F3EA),
                                    clockDialUnselectedContentColor = Color(0xFF14231A),
                                    selectorColor = Color(0xFF2D7A4F),
                                    containerColor = Color.White,
                                    periodSelectorSelectedContainerColor = Color(0xFFE4F1E8),
                                    periodSelectorSelectedContentColor = Color(0xFF2D7A4F),
                                    periodSelectorUnselectedContainerColor = Color.White,
                                    periodSelectorUnselectedContentColor = Color(0xFF5B6659),
                                    timeSelectorSelectedContainerColor = Color(0xFFE4F1E8),
                                    timeSelectorSelectedContentColor = Color(0xFF2D7A4F),
                                    timeSelectorUnselectedContainerColor = Color(0xFFF1F6F3),
                                    timeSelectorUnselectedContentColor = Color(0xFF14231A)
                                )
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val updatedSlot = SyncTimeSlot(timePickerState.hour, timePickerState.minute)
                        val newList = timeSlots.toMutableList()
                        if (index < newList.size) {
                            newList[index] = updatedSlot
                        } else {
                            newList.add(updatedSlot)
                        }
                        val sortedList = newList.sortedWith(compareBy({ it.hour }, { it.minute }))
                        timeSlots = sortedList
                        syncSettings.timeSlots = sortedList
                        if (scheduleEnabled) {
                            SyncScheduler.schedule(context)
                        }
                        editingSlotIndex = null
                    }) {
                        Text(
                            text = "OK",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2D7A4F)
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingSlotIndex = null }) {
                        Text(
                            text = "Batal",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF5B6659)
                        )
                    }
                }
            )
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
                text = "Sinkronisasi",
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
            // Status Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Head: Icon + Text
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (failedCount > 0) Color(0xFFFDE8E5) else Color(0xFFE4F1E8),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (failedCount > 0) Icons.Default.Warning else Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (failedCount > 0) Color(0xFFBF3333) else Color(0xFF2D7A4F),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = when {
                                    failedCount > 0 -> "$failedCount data gagal dikirim"
                                    unsyncedCount == 0 -> "Semua data sudah tersimpan"
                                    else -> "$unsyncedCount data belum tersimpan"
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (failedCount > 0) Color(0xFFBF3333) else Color(0xFF14231A),
                                lineHeight = 22.sp
                            )
                            Text(
                                text = if (lastSyncTime > 0) "Terakhir berhasil ${dateFormat.format(Date(lastSyncTime))}" else "Belum pernah sinkron",
                                fontSize = 13.sp,
                                color = Color(0xFF5B6659),
                                lineHeight = 18.sp
                            )
                        }
                    }

                    // Stats Grid Row (3 Columns)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF1F6F3),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "$unsyncedCount",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (failedCount > 0) Color(0xFFBF3333) else Color(0xFF14231A),
                                    lineHeight = 28.sp
                                )
                                Text(
                                    text = "menunggu dikirim",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF5B6659),
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF1F6F3),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "$lastReceivedCount",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF14231A),
                                    lineHeight = 28.sp
                                )
                                Text(
                                    text = "data baru diterima",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF5B6659),
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF1F6F3),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "$lastPhotoCount",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF14231A),
                                    lineHeight = 28.sp
                                )
                                Text(
                                    text = "foto",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF5B6659),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    // Sinkronkan Sekarang Button
                    Button(
                        onClick = { syncViewModel.syncAll(isAutomatic = false) },
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = Color(0xFFF5F3EA),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "Sinkronkan sekarang",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF5F3EA),
                                lineHeight = 22.sp
                            )
                        }
                    }
                }
            }

            // Antrean Sinkronisasi Card (Shown when failedCount > 0 or unsyncedCount > 0)
            if (failedCount > 0 || unsyncedCount > 0) {
                Surface(
                    onClick = onNavigateToQueue,
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(
                        width = if (failedCount > 0) 1.5.dp else 1.dp,
                        color = if (failedCount > 0) Color(0xFFBF3333) else Color(0xFFE3E9E5)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (failedCount > 0) Color(0xFFFDE8E5) else Color(0xFFF1F6F3),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (failedCount > 0) Icons.Default.Warning else Icons.Default.Sync,
                                    contentDescription = null,
                                    tint = if (failedCount > 0) Color(0xFFBF3333) else Color(0xFF2D7A4F),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Antrean sinkronisasi",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF14231A)
                            )
                            Text(
                                text = if (failedCount > 0) "$failedCount gagal · $unsyncedCount menunggu" else "$unsyncedCount menunggu",
                                fontSize = 13.sp,
                                color = Color(0xFF5B6659)
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color(0xFF14231A),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Auto Sync Settings Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Row 1: Sinkron otomatis Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Sinkron otomatis",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF14231A),
                                lineHeight = 20.sp
                            )
                            Text(
                                text = "Berjalan ${timeSlots.size} kali sehari",
                                fontSize = 13.sp,
                                color = Color(0xFF5B6659),
                                lineHeight = 18.sp
                            )
                        }

                        Switch(
                            checked = scheduleEnabled,
                            onCheckedChange = { enabled ->
                                scheduleEnabled = enabled
                                syncSettings.isScheduleEnabled = enabled
                                if (enabled) {
                                    SyncScheduler.schedule(context)
                                } else {
                                    SyncScheduler.cancel(context)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF2D7A4F)
                            )
                        )
                    }

                    if (scheduleEnabled) {
                        timeSlots.forEachIndexed { index, slot ->
                            HorizontalDivider(color = Color(0xFFE3E9E5))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = Color(0xFF5B6659),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = slot.getLabel(index, timeSlots.size),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF14231A),
                                        lineHeight = 20.sp
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { editingSlotIndex = index },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFE4F1E8)
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                                            Text(
                                                text = slot.formatted(),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2D7A4F),
                                                lineHeight = 20.sp
                                            )
                                        }
                                    }

                                    // Minimal 1 slot: Delete button only shown if size > 1
                                    if (timeSlots.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val newList = timeSlots.toMutableList().apply { removeAt(index) }
                                                val sortedList = newList.sortedWith(compareBy({ it.hour }, { it.minute }))
                                                timeSlots = sortedList
                                                syncSettings.timeSlots = sortedList
                                                if (scheduleEnabled) {
                                                    SyncScheduler.schedule(context)
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Hapus Waktu",
                                                tint = Color(0xFFBF3333),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Maksimal 3 slots: + Tambah waktu sinkron only shown if size < 3
                        if (timeSlots.size < 3) {
                            HorizontalDivider(color = Color(0xFFE3E9E5))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val nextHour = when (timeSlots.size) {
                                            1 -> (timeSlots[0].hour + 8) % 24
                                            2 -> (timeSlots[1].hour + 4) % 24
                                            else -> 12
                                        }
                                        val newSlot = SyncTimeSlot(nextHour, 0)
                                        val newList = (timeSlots + newSlot).sortedWith(compareBy({ it.hour }, { it.minute }))
                                        timeSlots = newList
                                        syncSettings.timeSlots = newList
                                        if (scheduleEnabled) {
                                            SyncScheduler.schedule(context)
                                        }
                                        val newIdx = newList.indexOf(newSlot)
                                        editingSlotIndex = if (newIdx >= 0) newIdx else newList.lastIndex
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = Color(0xFF2D7A4F),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "+ Tambah waktu sinkron",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF2D7A4F)
                                )
                            }
                        }
                    }
                }
            }

            // Note
            Text(
                text = "Jam sinkron bersifat perkiraan. Android dapat menundanya untuk menghemat baterai.",
                fontSize = 13.sp,
                color = Color(0xFF5B6659),
                lineHeight = 19.sp
            )
        }
    }
}
