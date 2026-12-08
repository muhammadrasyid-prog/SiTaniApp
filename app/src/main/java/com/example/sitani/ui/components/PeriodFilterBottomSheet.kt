package com.example.sitani.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.motion.SitaniHapticType
import com.example.sitani.ui.motion.sitaniPressable
import com.example.sitani.ui.theme.SurfaceWhite
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

private val monthNamesShort = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
)

enum class PeriodSheetTab { MONTH, CUSTOM }

private fun formatDateDisplayShort(dateStr: String): String {
    return try {
        val parsed = LocalDate.parse(dateStr)
        parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))
    } catch (_: Exception) {
        dateStr
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodFilterBottomSheet(
    onDismissRequest: () -> Unit,
    selectedCalendar: Calendar,
    onPeriodApplied: (PeriodMode, Calendar, String?, String?) -> Unit
) {
    val context = LocalContext.current
    val currentCal = remember { Calendar.getInstance() }
    val currentYear = currentCal.get(Calendar.YEAR)
    val currentMonth = currentCal.get(Calendar.MONTH)

    var sheetTab by remember { mutableStateOf(PeriodSheetTab.MONTH) }
    var tempYear by remember { mutableStateOf(selectedCalendar.get(Calendar.YEAR)) }
    var tempMonth by remember { mutableStateOf(selectedCalendar.get(Calendar.MONTH)) }

    var customStartDate by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1).toString()) }
    var customEndDate by remember { mutableStateOf(LocalDate.now().toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(2.dp),
                    color = Color(0xFFE3E9E5),
                    modifier = Modifier.size(width = 40.dp, height = 4.dp)
                ) {}
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pilih periode",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14231A),
                    lineHeight = 25.sp
                )
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = Color(0xFF5B6659)
                    )
                }
            }

            // Segmented Control Tabs (Bulan / Rentang kustom)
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
                    listOf(
                        PeriodSheetTab.MONTH to "Bulan",
                        PeriodSheetTab.CUSTOM to "Rentang kustom"
                    ).forEach { (tab, label) ->
                        val isSelected = sheetTab == tab
                        Surface(
                            onClick = { sheetTab = tab },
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

            if (sheetTab == PeriodSheetTab.MONTH) {
                // Year Stepper (‹ 2026 ›)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { tempYear-- }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Tahun sebelumnya",
                            tint = Color(0xFF14231A)
                        )
                    }

                    Text(
                        text = "$tempYear",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14231A),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    IconButton(
                        onClick = { if (tempYear < currentYear) tempYear++ },
                        enabled = tempYear < currentYear
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Tahun berikutnya",
                            tint = if (tempYear < currentYear) Color(0xFF14231A) else Color(0xFFE3E9E5)
                        )
                    }
                }

                // Month Grid (12 Months, 4 Rows x 3 Columns)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (row in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 3) {
                                val monthIdx = row * 3 + col
                                val isSelected = tempMonth == monthIdx
                                val isCurrent = tempYear == currentYear && monthIdx == currentMonth
                                val isFuture = tempYear == currentYear && monthIdx > currentMonth

                                Surface(
                                    onClick = { if (!isFuture) tempMonth = monthIdx },
                                    enabled = !isFuture,
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSelected -> Color(0xFF2D7A4F)
                                        isFuture -> Color(0xFFF8F9F8)
                                        else -> Color.White
                                    },
                                    border = when {
                                        isSelected -> null
                                        isCurrent -> BorderStroke(1.5.dp, Color(0xFF2D7A4F))
                                        else -> BorderStroke(1.dp, Color(0xFFE3E9E5))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .sitaniPressable(
                                            enabled = !isFuture,
                                            pressedScale = 0.96f,
                                            hapticType = SitaniHapticType.Light,
                                            onClick = { if (!isFuture) tempMonth = monthIdx }
                                        )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = monthNamesShort[monthIdx],
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected || isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            color = when {
                                                isSelected -> Color(0xFFF5F3EA)
                                                isFuture -> Color(0xFFA9BFB0)
                                                isCurrent -> Color(0xFF2D7A4F)
                                                else -> Color(0xFF14231A)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Custom Date Range Mode (Presets + Range Boxes)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Preset Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "7 hari" to {
                                customStartDate = LocalDate.now().minusDays(6).toString()
                                customEndDate = LocalDate.now().toString()
                            },
                            "30 hari" to {
                                customStartDate = LocalDate.now().minusDays(29).toString()
                                customEndDate = LocalDate.now().toString()
                            },
                            "3 bulan" to {
                                customStartDate = LocalDate.now().minusMonths(3).toString()
                                customEndDate = LocalDate.now().toString()
                            },
                            "Tahun ini" to {
                                customStartDate = LocalDate.now().withDayOfYear(1).toString()
                                customEndDate = LocalDate.now().toString()
                            }
                        ).forEach { (label, onClick) ->
                            Surface(
                                onClick = onClick,
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE3E9E5)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF14231A),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Dari & Sampai Range Boxes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Dari Box
                        Surface(
                            onClick = {
                                val cal = Calendar.getInstance()
                                runCatching {
                                    val parsed = LocalDate.parse(customStartDate)
                                    cal.set(parsed.year, parsed.monthValue - 1, parsed.dayOfMonth)
                                }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val m = String.format(Locale.US, "%02d", month + 1)
                                        val d = String.format(Locale.US, "%02d", dayOfMonth)
                                        val newStart = "$year-$m-$d"
                                        customStartDate = newStart
                                        if (runCatching { LocalDate.parse(newStart).isAfter(LocalDate.parse(customEndDate)) }.getOrDefault(false)) {
                                            customEndDate = newStart
                                        }
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).apply {
                                    datePicker.maxDate = System.currentTimeMillis()
                                }.show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.5.dp, Color(0xFF2D7A4F)),
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Dari",
                                    fontSize = 12.sp,
                                    color = Color(0xFF5B6659)
                                )
                                Text(
                                    text = formatDateDisplayShort(customStartDate),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF14231A)
                                )
                            }
                        }

                        // Sampai Box
                        Surface(
                            onClick = {
                                val cal = Calendar.getInstance()
                                runCatching {
                                    val parsed = LocalDate.parse(customEndDate)
                                    cal.set(parsed.year, parsed.monthValue - 1, parsed.dayOfMonth)
                                }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val m = String.format(Locale.US, "%02d", month + 1)
                                        val d = String.format(Locale.US, "%02d", dayOfMonth)
                                        val newEnd = "$year-$m-$d"
                                        customEndDate = newEnd
                                        if (runCatching { LocalDate.parse(newEnd).isBefore(LocalDate.parse(customStartDate)) }.getOrDefault(false)) {
                                            customStartDate = newEnd
                                        }
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).apply {
                                    datePicker.maxDate = System.currentTimeMillis()
                                }.show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.5.dp, Color(0xFF2D7A4F)),
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Sampai",
                                    fontSize = 12.sp,
                                    color = Color(0xFF5B6659)
                                )
                                Text(
                                    text = formatDateDisplayShort(customEndDate),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF14231A)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        tempYear = currentYear
                        tempMonth = currentMonth
                        sheetTab = PeriodSheetTab.MONTH
                        customStartDate = LocalDate.now().withDayOfMonth(1).toString()
                        customEndDate = LocalDate.now().toString()
                    },
                    border = BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = Color(0xFF14231A)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .width(120.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Atur ulang", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                Button(
                    onClick = {
                        val newCal = selectedCalendar.clone() as Calendar
                        newCal.set(Calendar.YEAR, tempYear)
                        newCal.set(Calendar.MONTH, tempMonth)
                        newCal.set(Calendar.DAY_OF_MONTH, 1)

                        val mode = if (sheetTab == PeriodSheetTab.MONTH) PeriodMode.MONTH else PeriodMode.CUSTOM
                        onPeriodApplied(mode, newCal, customStartDate, customEndDate)
                        onDismissRequest()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D7A4F)),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Terapkan", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF5F3EA))
                }
            }
        }
    }
}
