package com.example.sitani.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sitani.ui.theme.SurfaceWhite
import java.time.LocalDate
import java.util.Calendar

private val monthNamesShort = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
)

enum class PeriodSheetTab { MONTH, CUSTOM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodFilterBottomSheet(
    onDismissRequest: () -> Unit,
    selectedCalendar: Calendar,
    onPeriodApplied: (PeriodMode, Calendar, String?, String?) -> Unit
) {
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
                            imageVector = Icons.Default.KeyboardArrowLeft,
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

                    IconButton(onClick = { tempYear++ }) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = "Tahun berikutnya",
                            tint = Color(0xFF14231A)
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

                                Surface(
                                    onClick = { tempMonth = monthIdx },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) Color(0xFF2D7A4F) else Color.White,
                                    border = when {
                                        isSelected -> null
                                        isCurrent -> BorderStroke(1.5.dp, Color(0xFF2D7A4F))
                                        else -> BorderStroke(1.dp, Color(0xFFE3E9E5))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = monthNamesShort[monthIdx],
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected || isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            color = when {
                                                isSelected -> Color(0xFFF5F3EA)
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
                // Custom Date Range Mode
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DateField(
                        label = "Tanggal mulai",
                        dateString = customStartDate,
                        onDateSelected = { customStartDate = it }
                    )

                    DateField(
                        label = "Tanggal selesai",
                        dateString = customEndDate,
                        onDateSelected = { customEndDate = it }
                    )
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
                    },
                    border = BorderStroke(1.5.dp, Color(0xFFE3E9E5)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite, contentColor = Color(0xFF14231A)),
                    modifier = Modifier
                        .width(110.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Atur ulang", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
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
