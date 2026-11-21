package com.example.sitani

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sitani.data.SyncScheduler
import com.example.sitani.data.SyncSettings
import com.example.sitani.data.SyncViewModel
import com.example.sitani.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncSettingsScreen(
    onBack: () -> Unit,
    syncViewModel: SyncViewModel = viewModel()
) {
    val context = LocalContext.current
    val syncSettings = remember { SyncSettings(context) }
    
    var scheduleEnabled by remember { mutableStateOf(syncSettings.isScheduleEnabled) }
    var morningHour by remember { mutableStateOf(syncSettings.morningHour) }
    var morningMinute by remember { mutableStateOf(syncSettings.morningMinute) }
    var eveningHour by remember { mutableStateOf(syncSettings.eveningHour) }
    var eveningMinute by remember { mutableStateOf(syncSettings.eveningMinute) }
    var lastSyncTime by remember { mutableStateOf(syncSettings.lastSyncTime) }
    var lastSyncResult by remember { mutableStateOf(syncSettings.lastSyncResult) }
    
    var showMorningPicker by remember { mutableStateOf(false) }
    var showEveningPicker by remember { mutableStateOf(false) }
    
    val isSyncing by syncViewModel.isSyncing.collectAsState()
    val syncMessage by syncViewModel.syncMessage.collectAsState()

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")) }

    LaunchedEffect(Unit) {
        snapshotFlow { syncSettings.lastSyncTime }.collect {
            lastSyncTime = it
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { syncSettings.lastSyncResult }.collect {
            lastSyncResult = it
        }
    }

    if (showMorningPicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = morningHour,
            initialMinute = morningMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showMorningPicker = false },
            title = { Text("Pilih Jam Pagi") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(onClick = {
                    morningHour = timePickerState.hour
                    morningMinute = timePickerState.minute
                    syncSettings.morningHour = morningHour
                    syncSettings.morningMinute = morningMinute
                    if (scheduleEnabled) {
                        SyncScheduler.schedule(context)
                    }
                    showMorningPicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMorningPicker = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showEveningPicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = eveningHour,
            initialMinute = eveningMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showEveningPicker = false },
            title = { Text("Pilih Jam Sore") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(onClick = {
                    eveningHour = timePickerState.hour
                    eveningMinute = timePickerState.minute
                    syncSettings.eveningHour = eveningHour
                    syncSettings.eveningMinute = eveningMinute
                    if (scheduleEnabled) {
                        SyncScheduler.schedule(context)
                    }
                    showEveningPicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEveningPicker = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            Surface(color = BrandDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Text("Sinkronisasi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sinkronisasi terjadwal", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Otomatis dua kali sehari", fontSize = 12.sp, color = TextSecondary)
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
                            }
                        )
                    }
                }
            }

            if (scheduleEnabled) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Waktu Sinkronisasi", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pagi", fontSize = 14.sp)
                            TextButton(onClick = { showMorningPicker = true }) {
                                Text(
                                    String.format(Locale.getDefault(), "%02d:%02d", morningHour, morningMinute),
                                    fontWeight = FontWeight.Bold,
                                    color = BrandPrimary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sore", fontSize = 14.sp)
                            TextButton(onClick = { showEveningPicker = true }) {
                                Text(
                                    String.format(Locale.getDefault(), "%02d:%02d", eveningHour, eveningMinute),
                                    fontWeight = FontWeight.Bold,
                                    color = BrandPrimary
                                )
                            }
                        }

                        Text(
                            "Catatan: Jam sinkronisasi bersifat perkiraan; Android dapat menundanya untuk menghemat baterai.",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Status Terakhir", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (lastSyncTime > 0) {
                        Text(
                            "Terakhir sinkron: ${dateFormat.format(Date(lastSyncTime))}",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                        if (lastSyncResult.isNotBlank()) {
                            Text(
                                "Hasil: $lastSyncResult",
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }
                    } else {
                        Text("Belum pernah sinkron", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            }

            syncMessage?.let {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SuccessSurface)
                ) {
                    Text(it, modifier = Modifier.padding(16.dp), fontSize = 13.sp)
                }
            }

            Button(
                onClick = {
                    syncViewModel.syncAll(isAutomatic = false)
                },
                enabled = !isSyncing,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Sinkronkan sekarang")
                }
            }
        }
    }
}
